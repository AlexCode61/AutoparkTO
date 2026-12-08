package ru.avtopark.to.export;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CsvWriterTest {

    @Test
    void writesBomHeaderAndEscapesValues() {
        TableData table = new TableData("t", List.of("Госномер", "Комментарий", "Дата", "Пусто"),
                List.of(Arrays.asList("А123ВС95", "масло; фильтры \"Mann\"", LocalDate.of(2026, 12, 8), null)));
        String csv = new String(CsvWriter.write(table), StandardCharsets.UTF_8);

        assertThat(csv).startsWith("﻿Госномер;Комментарий;Дата;Пусто\r\n");
        assertThat(csv).contains("А123ВС95;\"масло; фильтры \"\"Mann\"\"\";08.12.2026;\r\n");
    }

    @Test
    void xlsxIsValidZip() {
        TableData table = new TableData("Техника", List.of("A", "B"), List.of(Arrays.asList(1, "x")));
        byte[] bytes = XlsxWriter.write(table);
        // XLSX — это ZIP-архив, начинается с сигнатуры PK
        assertThat(bytes[0]).isEqualTo((byte) 'P');
        assertThat(bytes[1]).isEqualTo((byte) 'K');
    }
}
