package com.mohamed.filesync.model;

import java.nio.file.Path;
import java.time.Instant;

public record FileRecord(
        Path path,
        long sizeBytes,
        Instant lastModified,
        String sha256
) {}
