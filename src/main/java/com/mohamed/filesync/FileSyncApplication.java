package com.mohamed.filesync;

import com.mohamed.filesync.io.DuplicateReportWriter;
import com.mohamed.filesync.service.BackupService;
import com.mohamed.filesync.service.DirectoryScanner;
import com.mohamed.filesync.service.DuplicateFinder;
import com.mohamed.filesync.service.FileHashService;

import java.nio.file.Path;

public final class FileSyncApplication {
    private FileSyncApplication() {}

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            printUsage();
            return;
        }

        int threads = Math.max(2, Runtime.getRuntime().availableProcessors());
        DirectoryScanner scanner = new DirectoryScanner();

        switch (args[0].toLowerCase()) {
            case "duplicates" -> {
                requireArgs(args, 2);
                Path root = Path.of(args[1]);
                var groups = new DuplicateFinder(scanner, new FileHashService())
                        .findDuplicates(root, threads);

                long recoverable = groups.stream().mapToLong(group -> group.recoverableBytes()).sum();
                System.out.printf("Found %d duplicate groups. Recoverable space: %d bytes%n",
                        groups.size(), recoverable);
                groups.forEach(group -> {
                    System.out.printf("%nHash: %s | Size: %d | Copies: %d%n",
                            group.sha256(), group.fileSize(), group.files().size());
                    group.files().forEach(file -> System.out.println("  " + file.path()));
                });

                Path report = new DuplicateReportWriter().writeCsv(
                        groups,
                        Path.of("reports", "duplicate-files.csv")
                );
                System.out.println("\nReport: " + report.toAbsolutePath());
            }
            case "backup" -> {
                requireArgs(args, 3);
                var summary = new BackupService(scanner).backup(
                        Path.of(args[1]),
                        Path.of(args[2]),
                        threads
                );
                System.out.printf(
                        "Copied: %d | Skipped: %d | Failed: %d | Bytes: %d | Time: %d ms%n",
                        summary.copiedFiles(),
                        summary.skippedFiles(),
                        summary.failedFiles(),
                        summary.copiedBytes(),
                        summary.duration().toMillis()
                );
            }
            default -> printUsage();
        }
    }

    private static void requireArgs(String[] args, int required) {
        if (args.length < required) {
            throw new IllegalArgumentException("Missing command arguments");
        }
    }

    private static void printUsage() {
        System.out.println("FileSync Java");
        System.out.println("Usage:");
        System.out.println("  duplicates <directory>");
        System.out.println("  backup <source-directory> <destination-directory>");
    }
}
