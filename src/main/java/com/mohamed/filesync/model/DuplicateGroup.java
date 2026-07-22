package com.mohamed.filesync.model;

import java.util.List;

public record DuplicateGroup(
        String sha256,
        long fileSize,
        List<FileRecord> files
) {
    public long recoverableBytes() {
        return fileSize * Math.max(0, files.size() - 1L);
    }
}
