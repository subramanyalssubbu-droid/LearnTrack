package com.airtribe.meditrack.util;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

/** Exports aggregate statistics only, never patients or phone numbers. */
public final class CSVUtil {
    private CSVUtil() { }

    public static void writeDoctorCounts(Path destination, Map<String, Long> counts) throws IOException {
        Path target = destination.toAbsolutePath();
        Files.createDirectories(target.getParent());
        try (BufferedWriter writer = Files.newBufferedWriter(target, StandardCharsets.UTF_8)) {
            writer.write("doctorId,appointmentCount");
            writer.newLine();
            for (var entry : new TreeMap<>(counts).entrySet()) {
                writer.write(escaped(entry.getKey()) + "," + entry.getValue());
                writer.newLine();
            }
        }
    }
    private static String escaped(String value) {
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
