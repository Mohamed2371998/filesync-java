# FileSync Java

FileSync is a Java 21 command-line utility for multithreaded directory backup and duplicate-file analysis. It uses Java NIO, SHA-256 hashing, collections, and `ExecutorService` to process files efficiently.

## Features

- Recursive directory scanning with Java NIO
- Duplicate detection using file-size pre-grouping and SHA-256 hashes
- Multithreaded hashing for faster analysis
- Parallel backup while preserving directory structure
- Skips destination files that have not changed
- Reports copied, skipped, and failed files
- Calculates recoverable storage from duplicates
- Exports duplicate results to CSV
- Prevents unsafe backup destinations inside the source folder

## Java concepts demonstrated

- Java NIO (`Path`, `Files`, directory walking)
- Multithreading and `ExecutorService`
- Thread-safe collections and atomic counters
- Streams, grouping, sorting, and records
- SHA-256 hashing and buffered I/O
- Exception handling and resource management
- Separation of services, models, and report output

## Project structure

```text
src/main/java/com/mohamed/filesync
├── io          CSV report generation
├── model       File, duplicate group, and backup result records
├── service     Scanning, hashing, duplicate detection, and backup
└── FileSyncApplication.java
```

## Compile

```bash
mkdir -p out
javac -d out $(find src/main/java -name "*.java")
```

On Windows PowerShell:

```powershell
New-Item -ItemType Directory -Force out | Out-Null
$files = Get-ChildItem -Recurse src/main/java -Filter *.java | ForEach-Object FullName
javac -d out $files
```

## Find duplicate files

```bash
java -cp out com.mohamed.filesync.FileSyncApplication duplicates "/path/to/folder"
```

The CSV report will be generated at:

```text
reports/duplicate-files.csv
```

## Back up a folder

```bash
java -cp out com.mohamed.filesync.FileSyncApplication backup "/source" "/destination"
```

Running the same command again will skip files that have not changed.

## Run the self-test

```bash
javac -d out $(find src/main/java src/test/java -name "*.java")
java -ea -cp out com.mohamed.filesync.FileSyncSelfTest
```

## Design decisions

Files are first grouped by size. SHA-256 is only calculated for size groups containing more than one file, which avoids hashing files that cannot possibly be duplicates. Backup tasks run in a fixed thread pool and preserve each file's relative path.

## Planned improvements

- Desktop interface with JavaFX
- Scheduled backups
- Include/exclude file patterns
- Progress events and cancellation
- Incremental backup manifest
- Optional duplicate cleanup with a confirmation workflow

## Author

Mohamed Essmat
