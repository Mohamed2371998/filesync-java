package com.mohamed.filesync.model;

import java.time.Duration;

public record BackupSummary(
        int copiedFiles,
        int skippedFiles,
        int failedFiles,
        long copiedBytes,
        Duration duration
) {}
