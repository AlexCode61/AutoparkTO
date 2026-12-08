package ru.avtopark.to.export;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Формат экспорта: XLSX — Excel, CSV — текст (UTF-8 с BOM, разделитель «;», открывается в Excel)")
public enum ExportFormat {
    XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
    CSV("csv", "text/csv;charset=UTF-8");

    private final String extension;
    private final String contentType;

    ExportFormat(String extension, String contentType) {
        this.extension = extension;
        this.contentType = contentType;
    }

    public String extension() {
        return extension;
    }

    public String contentType() {
        return contentType;
    }
}
