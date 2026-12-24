package ru.sfedu.blockchain.util;

import org.apache.log4j.Logger;

import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Форматирование объектов и коллекций в текстовые таблицы.
 */
public final class TableFormatter {

    private static final Logger log = Logger.getLogger(TableFormatter.class);

    private TableFormatter() {
    }

    /**
     * Форматирует объект или коллекцию в читаемую текстовую таблицу.
     *
     * @param data данные для вывода (объект, коллекция или карта)
     * @return строковое табличное представление данных.
     */
    public static String format(Object data) {
        if (data == null) {
            return "none";
        }
        if (data instanceof Collection) {
            return formatCollection((Collection<?>) data);
        }
        if (data.getClass().isArray()) {
            return formatArray(data);
        }
        if (data instanceof Map) {
            return formatMap((Map<?, ?>) data);
        }
        if (isScalar(data)) {
            return String.valueOf(data);
        }
        Map<String, Object> map = JsonConverter.objectToMap(data);
        if (map.isEmpty()) {
            return "{}";
        }
        return formatKeyValue(map);
    }

    private static String formatArray(Object array) {
        int length = Array.getLength(array);
        List<Object> values = new ArrayList<>(length);
        for (int i = 0; i < length; i++) {
            values.add(Array.get(array, i));
        }
        return formatCollection(values);
    }

    private static String formatCollection(Collection<?> values) {
        if (values == null || values.isEmpty()) {
            return "[]";
        }
        List<Map<String, Object>> rows = new ArrayList<>();
        Set<String> columns = new LinkedHashSet<>();
        for (Object value : values) {
            Map<String, Object> row = toRow(value);
            rows.add(row);
            columns.addAll(row.keySet());
        }
        if (rows.size() == 1 && columns.isEmpty()) {
            return "[]";
        }
        return render(columns, rows);
    }

    private static Map<String, Object> toRow(Object value) {
        if (value == null) {
            return new LinkedHashMap<>();
        }
        if (value instanceof Map) {
            Map<String, Object> row = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) value).entrySet()) {
                row.put(String.valueOf(entry.getKey()), entry.getValue());
            }
            return row;
        }
        if (isScalar(value)) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("value", value);
            return row;
        }
        return JsonConverter.objectToMap(value);
    }

    private static String formatMap(Map<?, ?> map) {
        if (map == null || map.isEmpty()) {
            return "{}";
        }
        Map<String, Object> ordered = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            ordered.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        return formatKeyValue(ordered);
    }

    private static String formatKeyValue(Map<String, Object> map) {
        List<Map<String, Object>> rows = new ArrayList<>();
        Set<String> columns = new LinkedHashSet<>();
        columns.add("Field");
        columns.add("Value");
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("Field", entry.getKey());
            row.put("Value", entry.getValue());
            rows.add(row);
        }
        return render(columns, rows);
    }

    private static String render(Set<String> columns, List<Map<String, Object>> rows) {
        if (columns.isEmpty()) {
            return "[]";
        }
        List<String> headers = new ArrayList<>(columns);
        List<List<String>> cells = new ArrayList<>();
        int[] widths = new int[headers.size()];
        for (int i = 0; i < headers.size(); i++) {
            widths[i] = headers.get(i).length();
        }
        for (Map<String, Object> row : rows) {
            List<String> rowCells = new ArrayList<>();
            for (int i = 0; i < headers.size(); i++) {
                String cell = toCell(row.get(headers.get(i)));
                rowCells.add(cell);
                if (cell.length() > widths[i]) {
                    widths[i] = cell.length();
                }
            }
            cells.add(rowCells);
        }
        String border = buildBorder(widths);
        StringBuilder builder = new StringBuilder();
        builder.append(border).append('\n');
        builder.append(buildRow(headers, widths)).append('\n');
        builder.append(border);
        for (List<String> row : cells) {
            builder.append('\n').append(buildRow(row, widths));
        }
        builder.append('\n').append(border);
        return builder.toString();
    }

    private static String buildBorder(int[] widths) {
        StringBuilder builder = new StringBuilder("+");
        for (int width : widths) {
            for (int i = 0; i < width + 2; i++) {
                builder.append('-');
            }
            builder.append('+');
        }
        return builder.toString();
    }

    private static String buildRow(List<String> values, int[] widths) {
        StringBuilder builder = new StringBuilder("|");
        for (int i = 0; i < widths.length; i++) {
            String value = i < values.size() ? values.get(i) : "";
            builder.append(' ').append(value);
            for (int pad = value.length(); pad < widths[i]; pad++) {
                builder.append(' ');
            }
            builder.append(" |");
        }
        return builder.toString();
    }

    private static String toCell(Object value) {
        if (value == null) {
            return "";
        }
        String text;
        if (value instanceof Map || value instanceof Collection
                || value.getClass().isArray()) {
            try {
                text = JsonConverter.objectToJson(value);
            } catch (RuntimeException ex) {
                log.debug("toCell[1]: cannot format value as JSON, using string value", ex);
                text = String.valueOf(value);
            }
        } else if (value instanceof Enum) {
            text = ((Enum<?>) value).name();
        } else {
            text = String.valueOf(value);
        }
        return text.replace("\r", " ").replace("\n", "\\n");
    }

    private static boolean isScalar(Object value) {
        return value instanceof CharSequence
                || value instanceof Number
                || value instanceof Boolean
                || value instanceof Character
                || value instanceof Enum
                || value instanceof java.time.temporal.TemporalAccessor;
    }
}
