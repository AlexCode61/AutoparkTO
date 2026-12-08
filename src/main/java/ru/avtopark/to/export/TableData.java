package ru.avtopark.to.export;

import java.util.List;

/** Табличные данные для экспорта: заголовки и строки значений (String, Number, LocalDate, null). */
public record TableData(String sheetName, List<String> headers, List<List<Object>> rows) {
}
