package com.mohamed.filesync.io;

import com.mohamed.filesync.model.DuplicateGroup;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class DuplicateReportWriter {

    public Path writeCsv(List<DuplicateGroup> groups, Path output) throws IOException {
        List<String> rows = new ArrayList<>();
        rows.add("Group,SHA-256,File Size,Recoverable Bytes,File Path");
        int groupNumber = 1;
        for (DuplicateGroup group : groups) {
            for (var file : group.files()) {
                rows.add(groupNumber + "," + group.sha256() + "," + group.fileSize() + ","
                        + group.recoverableBytes() + "," + csv(file.path().toAbsolutePath().toString()));
            }
            groupNumber++;
        }
        Path parent = output.toAbsolutePath().getParent();
        if (parent != null) Files.createDirectories(parent);
        Files.write(output, rows, StandardCharsets.UTF_8);
        return output;
    }

    private static String csv(String value) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
