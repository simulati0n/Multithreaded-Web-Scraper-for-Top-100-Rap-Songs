import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.Pattern;

public class Scraper {

    public static void main(String[] args) throws InterruptedException {
        boolean filterMode = args.length >= 1;
        
        // Normalize target artists
        List<String> targetArtists = new ArrayList<>();
        if (filterMode) {
            for (String arg : args) {
                targetArtists.add(arg.toLowerCase().trim());
            }
        }

        String url = "https://www.popvortex.com/music/charts/top-rap-songs.php";

        // Thread-safe storage
        ConcurrentHashMap<String, String> matchedSongs = new ConcurrentHashMap<>();

        // Optimal thread pool: 10 threads for 100 songs (10 songs per thread)
        ExecutorService executor = Executors.newFixedThreadPool(10);
        List<Future<?>> futures = new ArrayList<>();

        try {
            Document doc = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                    .timeout(10000)
                    .get();

            List<Element> artistElements = doc.select("em.artist").stream().limit(100).toList();
            List<Element> titleElements = doc.select("cite.title").stream().limit(100).toList();

            Pattern splitRegex = Pattern.compile("[,&]\\s*");

            /**
             * Concurrently process all songs from the chart:
             * - Iterates through each song (artist + title pair)
             * - Submits each song as a separate task to the thread pool for parallel processing
             * - Each thread extracts artist names and song title, handles featured artists,
             *   and either displays all songs or filters by target artist(s)
             * - Results are stored thread-safely in ConcurrentHashMap
             * - This allows ~10 songs to be processed simultaneously instead of sequentially
             */
            for (int i = 0; i < artistElements.size(); i++) {
                final int idx = i;
                futures.add(executor.submit(() -> {
                    long threadId = Thread.currentThread().getId();
                    String threadName = Thread.currentThread().getName();
                    
                    // Bounds checking before array access
                    if (idx >= artistElements.size() || idx >= titleElements.size()) {
                        System.err.printf("[Thread-%d/%s] Index out of bounds for song #%d%n", 
                                threadId, threadName, idx + 1);
                        return;
                    }
                    
                    Element artistEl = artistElements.get(idx);
                    Element titleEl = titleElements.get(idx);

                    String rawArtists = artistEl.text();
                    // Use the Pattern consistently instead of String.split()
                    String[] artists = splitRegex.split(rawArtists.toLowerCase());
                    String title = titleEl.text();

                    if (!filterMode) {
                        // No filter: print all songs with thread info
                        System.out.printf("[Thread-%d/%s] Processing song #%d: %s - %s%n", 
                                threadId, threadName, idx + 1, rawArtists, title);
                        matchedSongs.put(title, rawArtists);
                    } else {
                        // Extract featured artists if present
                        List<String> features = new ArrayList<>();
                        int featIdx = title.toLowerCase().indexOf("feat.");
                        if (featIdx != -1) {
                            String featStr = title.substring(featIdx + 5).replace(")", "").trim();
                            features.addAll(Arrays.asList(splitRegex.split(featStr.toLowerCase())));
                        }

                        // Check if any target artist matches
                        boolean match = targetArtists.stream().anyMatch(a ->
                                Arrays.asList(artists).contains(a) || features.contains(a)
                        );

                        if (match) {
                            System.out.printf("[Thread-%d/%s] Found match #%d: %s - %s%n", 
                                    threadId, threadName, idx + 1, rawArtists, title);
                            matchedSongs.put(title, rawArtists);
                        }
                    }
                }));
            }

        } catch (IOException e) {
            System.err.println("Error fetching page: " + e.getMessage());
            e.printStackTrace();
        } catch (Exception e) {
            System.err.println("Unexpected error while parsing page: " + e.getMessage());
            e.printStackTrace();
        }

        // Wait for all tasks to complete
        for (Future<?> f : futures) {
            try {
                f.get();
            } catch (ExecutionException e) {
                System.err.println("Error processing song: " + e.getCause());
            }
        }

        executor.shutdown();
        executor.awaitTermination(10, TimeUnit.SECONDS);

        // Print summary
        System.out.println("\n==== Summary ====");
        if (filterMode) {
            System.out.println("Filtered songs for artist(s): " + String.join(", ", targetArtists));
            if (matchedSongs.isEmpty()) {
                System.out.println("No songs found for your artist(s).");
            } else {
                System.out.println("Total matches: " + matchedSongs.size());
            }
        } else {
            System.out.println("Total songs scraped: " + matchedSongs.size());
            System.out.println("Thread pool size: 10 threads");
        }
    }
}
