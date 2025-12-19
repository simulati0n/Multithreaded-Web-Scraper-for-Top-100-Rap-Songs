# Top 100 Rap Song Scraper

A concurrent web scraper that retrieves and filters the top 100 rap songs from PopVortex charts using multi-threaded processing for optimal performance.

## Features

- **Concurrent Processing**: Utilizes a fixed thread pool of 10 threads to efficiently process 100 songs (~10 songs per thread)
- **Dual Operating Modes**:
  - **No Filter Mode**: Scrapes and displays all 100 songs with real-time thread information
  - **Filter Mode**: Searches for songs by specified artist(s) and displays matches only
- **Thread Visibility**: Each output includes thread ID and name to demonstrate concurrent processing
- **Featured Artist Detection**: Automatically detects and matches featured artists in song titles
- **Multi-Artist Support**: Filter by multiple artists simultaneously

## Architecture

### Threading Model
The scraper employs a **10-thread fixed pool** to optimize concurrent processing:
- **Total Songs**: 100 songs from the chart
- **Thread Pool Size**: 10 threads
- **Work Distribution**: ~10 songs per thread
- **Optimal Ratio**: Balances parallelism with overhead for web scraping tasks

This configuration ensures efficient utilization of system resources while maintaining responsive performance.

## Requirements

- Java 11 or higher
- [JSoup](https://jsoup.org/) library (for HTML parsing)

## Installation

1. Clone or download this repository
2. Download JSoup JAR from [jsoup.org/download](https://jsoup.org/download)
3. Place the JSoup JAR file in the `lib/` directory

## Compilation

```bash
javac -cp "lib/*" -d bin src/Scraper.java
```

## Usage

### Display All Songs (No Filter)
```bash
java -cp "bin;lib/*" Scraper
```
**Output**: All 100 songs with thread processing information:
```
[Thread-23/pool-1-thread-3] Processing song #15: Drake - Rich Flex
[Thread-19/pool-1-thread-1] Processing song #8: SZA - Kill Bill
...
```

### Filter by Single Artist
```bash
java -cp "bin;lib/*" Scraper "drake"
```

### Filter by Multiple Artists
```bash
java -cp "bin;lib/*" Scraper "drake" "sza" "21 savage"
```

**Note**: Pass each artist as a separate argument. Use quotes for multi-word names:
```bash
java -cp "bin;lib/*" Scraper "kendrick lamar" "travis scott"
```

## Output Format

### No Filter Mode
```
[Thread-ID/Thread-Name] Processing song #N: Artist - Song Title
```

### Filter Mode
```
[Thread-ID/Thread-Name] Found match #N: Artist - Song Title
```

### Summary
```
==== Summary ====
Total songs scraped: 100
Thread pool size: 10 threads
```

## Technical Details

- **Web Source**: [PopVortex Top Rap Songs](https://www.popvortex.com/music/charts/top-rap-songs.php)
- **HTML Parser**: JSoup for DOM traversal and element selection
- **Concurrency**: `ExecutorService` with fixed thread pool
- **Thread Safety**: `ConcurrentHashMap` for storing matched songs
- **Pattern Matching**: Case-insensitive artist matching with featured artist detection

## Performance

With 10 threads processing 100 songs:
- **Average throughput**: ~10 concurrent HTTP/parsing operations
- **Work distribution**: Evenly divided across thread pool
- **Scalability**: Fixed overhead regardless of filter criteria (1 or 10+ artists)