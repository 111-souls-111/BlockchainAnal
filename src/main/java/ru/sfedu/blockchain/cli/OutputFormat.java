package ru.sfedu.blockchain.cli;

import java.util.Locale;

public enum OutputFormat {

    TABLE,
    JSON;

    public static OutputFormat parse(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return TABLE;
        }
        String normalized = rawValue.trim().toUpperCase(Locale.ROOT);
        for (OutputFormat format : values()) {
            if (format.name().equals(normalized)) {
                return format;
            }
        }
        throw new CliUsageException("Unsupported output format: " + rawValue
                + ". Supported: table, json");
    }
}
