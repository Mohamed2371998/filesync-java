package com.mohamed.filesync;

import com.mohamed.filesync.service.BackupService;
import com.mohamed.filesync.service.DirectoryScanner;
import com.mohamed.filesync.service.DuplicateFinder;
import com.mohamed.filesync.service.FileHashService;

import java.nio.file.Files;

public final class FileSyncSelfTest {
    public static void main(String[] args) throws Exception {
        var root = Files.createTempDirectory("filesync-test");
        var backup = Files.createTempDirectory("filesync-backup");
        Files.writeString(root.resolve("a.txt"), "same content");
        Files.writeString(root.resolve("b.txt"), "same content");
        Files.writeString(root.resolve("different.txt"), "different");

        var scanner = new DirectoryScanner();
        var groups = new DuplicateFinder(scanner, new FileHashService())
                .findDuplicates(root, 2);
        assert groups.size() == 1 : "Expected one duplicate group";
        assert groups.getFirst().files().size() == 2 : "Expected two duplicate files";

        var summary = new BackupService(scanner).backup(root, backup, 2);
        assert summary.copiedFiles() == 3 : "Expected three copied files";
        assert Files.exists(backup.resolve("a.txt")) : "Backup file is missing";

        System.out.println("All FileSync self-tests passed.");
    }
}
