package com.mohamed.filesync.service;

import com.mohamed.filesync.model.DuplicateGroup;
import com.mohamed.filesync.model.FileRecord;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

public final class DuplicateFinder {
    private final DirectoryScanner scanner;
    private final FileHashService hashService;

    public DuplicateFinder(DirectoryScanner scanner, FileHashService hashService) {
        this.scanner = scanner;
        this.hashService = hashService;
    }

    public List<DuplicateGroup> findDuplicates(Path root, int threadCount) throws IOException {
        List<Path> files = scanner.scanRegularFiles(root);

        Map<Long, List<Path>> sameSizeCandidates = files.stream()
                .collect(Collectors.groupingBy(this::safeSize));

        List<Path> candidates = sameSizeCandidates.values().stream()
                .filter(group -> group.size() > 1)
                .flatMap(List::stream)
                .toList();

        Map<String, List<FileRecord>> byHash = new ConcurrentHashMap<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(Math.max(1, threadCount))) {
            List<Future<?>> tasks = new ArrayList<>();
            for (Path file : candidates) {
                tasks.add(executor.submit(() -> {
                    try {
                        FileRecord record = new FileRecord(
                                file,
                                Files.size(file),
                                Files.getLastModifiedTime(file).toInstant(),
                                hashService.sha256(file)
                        );
                        byHash.computeIfAbsent(record.sha256(), ignored ->
                                java.util.Collections.synchronizedList(new ArrayList<>())).add(record);
                    } catch (IOException e) {
                        System.err.println("Could not hash " + file + ": " + e.getMessage());
                    }
                }));
            }
            waitFor(tasks);
        }

        return byHash.values().stream()
                .filter(group -> group.size() > 1)
                .map(group -> {
                    List<FileRecord> sorted = group.stream()
                            .sorted(Comparator.comparing(record -> record.path().toString()))
                            .toList();
                    return new DuplicateGroup(sorted.getFirst().sha256(), sorted.getFirst().sizeBytes(), sorted);
                })
                .sorted(Comparator.comparingLong(DuplicateGroup::recoverableBytes).reversed())
                .toList();
    }

    private long safeSize(Path file) {
        try {
            return Files.size(file);
        } catch (IOException e) {
            return Long.MIN_VALUE;
        }
    }

    private static void waitFor(List<Future<?>> tasks) {
        for (Future<?> task : tasks) {
            try {
                task.get();
            } catch (Exception e) {
                throw new IllegalStateException("Parallel file processing failed", e);
            }
        }
    }
}
