package ru.avtopark.to.export;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** CSV для Excel: UTF-8 с BOM, разделитель «;», экранирование кавычками по RFC 4180. */
public final class CsvWriter {

    public static final char SEPARATOR = ';';
    private static final String BOM = "﻿";
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    private CsvWriter() {
    }

    public static byte[] write(TableData table) {
        StringBuilder sb = new StringBuilder(BOM);
        appendRow(sb, table.headers().stream().map(h -> (Object) h).toList());
        for (List<Object> row : table.rows()) {
            appendRow(sb, row);
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    static String escape(Object value) {
        if (value == null) {
            return "";
        }
        String s;
        if (value instanceof LocalDate d) {
            s = d.format(DATE);
        } else if (value instanceof OffsetDateTime dt) {
            s = dt.format(DATE_TIME);
        } else if (value instanceof Double dbl) {
            s = String.valueOf(dbl).replace('.', ',');
        } else {
            s = value.toString();
        }
        boolean needsQuotes = s.indexOf(SEPARATOR) >= 0 || s.indexOf('"') >= 0
                || s.indexOf('\n') >= 0 || s.indexOf('\r') >= 0;
        if (needsQuotes) {
            return '"' + s.replace("\"", "\"\"") + '"';
        }
        return s;
    }

    private static void appendRow(StringBuilder sb, List<Object> row) {
        for (int i = 0; i < row.size(); i++) {
            if (i > 0) {
                sb.append(SEPARATOR);
            }
            sb.append(escape(row.get(i)));
        }
        sb.append("\r\n");
    }
}
