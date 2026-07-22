package com.mohamed.filesync.service;

import com.mohamed.filesync.model.BackupSummary;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.Executors;

public final class BackupService {
    private final DirectoryScanner scanner;

    public BackupService(DirectoryScanner scanner) {
        this.scanner = scanner;
    }

    public BackupSummary backup(Path source, Path destination, int threadCount) throws IOException {
        if (source.toAbsolutePath().normalize().equals(destination.toAbsolutePath().normalize())) {
            throw new IllegalArgumentException("Source and destination must be different");
        }
        if (destination.toAbsolutePath().normalize().startsWith(source.toAbsolutePath().normalize())) {
            throw new IllegalArgumentException("Destination cannot be inside the source directory");
        }

        List<Path> files = scanner.scanRegularFiles(source);
        Files.createDirectories(destination);

        AtomicInteger copied = new AtomicInteger();
        AtomicInteger skipped = new AtomicInteger();
        AtomicInteger failed = new AtomicInteger();
        AtomicLong bytes = new AtomicLong();
        Instant started = Instant.now();

        try (var executor = Executors.newFixedThreadPool(Math.max(1, threadCount))) {
            List<Future<?>> tasks = new ArrayList<>();
            for (Path sourceFile : files) {
                tasks.add(executor.submit(() -> {
                    Path relative = source.relativize(sourceFile);
                    Path destinationFile = destination.resolve(relative);
                    try {
                        Files.createDirectories(destinationFile.getParent());
                        if (isUnchanged(sourceFile, destinationFile)) {
                            skipped.incrementAndGet();
                            return;
                        }
                        Files.copy(sourceFile, destinationFile,
                                StandardCopyOption.REPLACE_EXISTING,
                                StandardCopyOption.COPY_ATTRIBUTES);
                        copied.incrementAndGet();
                        bytes.addAndGet(Files.size(sourceFile));
                    } catch (IOException e) {
                        failed.incrementAndGet();
                        System.err.println("Backup failed for " + sourceFile + ": " + e.getMessage());
                    }
                }));
            }
            waitFor(tasks);
        }

        return new BackupSummary(
                copied.get(),
                skipped.get(),
                failed.get(),
                bytes.get(),
                Duration.between(started, Instant.now())
        );
    }

    private boolean isUnchanged(Path source, Path destination) throws IOException {
        if (!Files.exists(destination)) return false;
        return Files.size(source) == Files.size(destination)
                && Files.getLastModifiedTime(source).equals(Files.getLastModifiedTime(destination));
    }

    private static void waitFor(List<Future<?>> tasks) {
        for (Future<?> task : tasks) {
            try {
                task.get();
            } catch (Exception e) {
                throw new IllegalStateException("Parallel backup failed", e);
            }
        }
    }
}
