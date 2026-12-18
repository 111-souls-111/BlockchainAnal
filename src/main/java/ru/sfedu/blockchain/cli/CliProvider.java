package ru.sfedu.blockchain.cli;

import java.util.Locale;

/**
 * Провайдер данных CLI.
 */
public enum CliProvider {
    CSV,
    XML,
    DB,
    ETH,
    SERVICE,
    HISTORY;

    /**
     * Определяет провайдер данных CLI по имени или алиасу.
     *
     * @param value имя провайдера (csv, xml, db, history и другие)
     * @return провайдер CLI.
     */
    public static CliProvider parse(String value) {
        if (value == null || value.isBlank()) {
            throw new CliUsageException("Provider is required. Supported: csv, xml, db, eth, service, history");
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        switch (normalized) {
            case "csv":
                return CSV;
            case "xml":
                return XML;
            case "db":
            case "jdbc":
            case "postgres":
            case "h2":
                return DB;
            case "eth":
            case "ethereum":
                return ETH;
            case "service":
            case "blockchain":
                return SERVICE;
            case "history":
            case "mongo":
                return HISTORY;
            default:
                throw new CliUsageException("Unknown provider: " + value
                        + ". Supported: csv, xml, db, eth, service, history");
        }
    }
}
