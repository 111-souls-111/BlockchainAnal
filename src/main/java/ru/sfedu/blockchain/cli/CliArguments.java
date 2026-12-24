package ru.sfedu.blockchain.cli;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Set;

/**
 * Разобранные аргументы командной строки: опции и позиционные параметры.
 */
public final class CliArguments {

    private static final Set<String> KNOWN_OPTIONS = Set.of(
            "provider", "command", "entity", "id", "args", "arg", "field",
            "from", "to", "follow", "iterations", "address", "top", "limit",
            "number", "hash", "contract", "help", "version", "verbose", "format",
            "history", "actor", "status", "detect");

    private final Map<String, List<String>> options;
    private final List<String> positionals;

    private CliArguments(Map<String, List<String>> options, List<String> positionals) {
        this.options = options;
        this.positionals = positionals;
    }

    /**
     * Разбирает аргументы командной строки на опции и позиционные параметры.
     *
     * @param args аргументы командной строки
     * @return объект с разобранными аргументами CLI.
     */
    public static CliArguments parse(String[] args) {
        Map<String, List<String>> options = new LinkedHashMap<>();
        List<String> positionals = new ArrayList<>();
        if (args != null) {
            for (int i = 0; i < args.length; i++) {
                String token = args[i];
                if (token == null) {
                    continue;
                }
                String trimmed = token.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }
                if (!trimmed.startsWith("-")) {
                    positionals.add(trimmed);
                    continue;
                }
                String body = trimmed.startsWith("--") ? trimmed.substring(2)
                        : trimmed.substring(1);
                if (body.isEmpty()) {
                    throw new CliUsageException("Invalid empty option");
                }
                String name;
                String value = null;
                int equals = body.indexOf('=');
                if (equals >= 0) {
                    name = body.substring(0, equals);
                    value = body.substring(equals + 1);
                } else {
                    name = body;
                }
                name = canonicalName(name);
                if (!KNOWN_OPTIONS.contains(name)) {
                    throw new CliUsageException("Unknown option: " + trimmed);
                }
                if (value == null && isFlag(name)) {
                    value = "true";
                } else if (value == null && i + 1 < args.length
                        && (args[i + 1] == null || !args[i + 1].trim().startsWith("-"))) {
                    value = args[++i];
                } else if (value == null) {
                    value = "";
                }
                options.computeIfAbsent(name, key -> new ArrayList<>()).add(value);
            }
        }
        return new CliArguments(options, positionals);
    }

    private static String canonicalName(String rawName) {
        String name = rawName.trim().toLowerCase();
        if ("p".equals(name)) {
            return "provider";
        }
        if ("c".equals(name)) {
            return "command";
        }
        if ("h".equals(name)) {
            return "help";
        }
        if ("v".equals(name)) {
            return "verbose";
        }
        if ("f".equals(name)) {
            return "format";
        }
        return name;
    }

    private static boolean isFlag(String name) {
        return "help".equals(name) || "version".equals(name)
                || "follow".equals(name) || "verbose".equals(name)
                || "history".equals(name) || "detect".equals(name);
    }

    /**
     * Проверяет наличие опции или позиционного параметра с указанным именем.
     *
     * @param name имя опции или позиционного параметра
     * @return true, если параметр присутствует в аргументах.
     */
    public boolean has(String name) {
        return options.containsKey(name);
    }

    /**
     * Возвращает значение булевой опции-флага.
     *
     * @param name имя опции-флага
     * @return true, если флаг задан в аргументах.
     */
    public boolean flag(String name) {
        List<String> values = options.get(name);
        if (values == null || values.isEmpty()) {
            return false;
        }
        String value = values.get(values.size() - 1);
        if (value == null || value.isBlank()) {
            return true;
        }
        return "true".equalsIgnoreCase(value.trim());
    }

    /**
     * Возвращает значение необязательной опции.
     *
     * @param name имя опции
     * @return Optional со значением опции или пустой Optional, если опция не задана.
     */
    public Optional<String> optional(String name) {
        List<String> values = options.get(name);
        if (values == null || values.isEmpty()) {
            return Optional.empty();
        }
        String value = values.get(values.size() - 1);
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(value.trim());
    }

    /**
     * Возвращает значение необязательной опции с учётом основного имени и алиаса.
     *
     * @param primary основное имя опции
     * @param alias альтернативное имя опции
     * @return Optional со значением опции или пустой Optional, если опция не задана.
     */
    public Optional<String> optional(String primary, String alias) {
        Optional<String> value = optional(primary);
        return value.isPresent() ? value : optional(alias);
    }

    /**
     * Возвращает обязательное значение опции или выбрасывает ошибку аргументов.
     *
     * @param name имя обязательной опции
     * @return значение обязательной опции.
     */
    public String require(String name) {
        return optional(name).orElseThrow(
                () -> new CliUsageException("Missing required option --" + name));
    }

    /**
     * Возвращает все значения повторяющейся опции.
     *
     * @param name имя опции
     * @return список значений опции (пустой список, если опция не задана).
     */
    public List<String> values(String name) {
        List<String> values = options.get(name);
        return values == null ? Collections.emptyList() : Collections.unmodifiableList(values);
    }

    /**
     * Возвращает позиционные параметры команды.
     *
     * @return список позиционных параметров.
     */
    public List<String> positionals() {
        return Collections.unmodifiableList(positionals);
    }

    /**
     * Читает обязательную целочисленную опцию.
     *
     * @param name имя обязательной опции
     * @return значение опции как long.
     */
    public long requireLong(String name) {
        return parseLong(name, require(name));
    }

    /**
     * Читает необязательную целочисленную опцию.
     *
     * @param name имя опции
     * @return OptionalLong со значением опции.
     */
    public OptionalLong optionalLong(String name) {
        Optional<String> value = optional(name);
        if (!value.isPresent()) {
            return OptionalLong.empty();
        }
        return OptionalLong.of(parseLong(name, value.get()));
    }

    /**
     * Читает обязательную положительную целочисленную опцию.
     *
     * @param name имя обязательной опции
     * @return положительное целое значение опции.
     */
    public int requirePositiveInt(String name) {
        String value = require(name);
        int parsed;
        try {
            parsed = Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            throw new CliUsageException("Option --" + name + " must be an integer: " + value);
        }
        if (parsed <= 0) {
            throw new CliUsageException("Option --" + name + " must be positive: " + value);
        }
        return parsed;
    }

    private long parseLong(String name, String value) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ex) {
            throw new CliUsageException("Option --" + name + " must be an integer: " + value);
        }
    }
}
