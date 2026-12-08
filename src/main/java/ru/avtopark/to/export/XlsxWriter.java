package ru.avtopark.to.export;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.CreationHelper;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;

/**
 * Генерация .xlsx через Apache POI. Ширина колонок считается по длине текста,
 * без autoSizeColumn (тот требует шрифтов AWT и падает в «голых» Docker-образах).
 */
public final class XlsxWriter {

    private static final int MAX_COLUMN_CHARS = 60;

    private XlsxWriter() {
    }

    public static byte[] write(TableData table) {
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet(table.sheetName());
            CreationHelper helper = wb.getCreationHelper();

            Font bold = wb.createFont();
            bold.setBold(true);
            CellStyle header = wb.createCellStyle();
            header.setFont(bold);
            header.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
            header.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            header.setBorderBottom(BorderStyle.THIN);
            header.setWrapText(true);

            CellStyle date = wb.createCellStyle();
            date.setDataFormat(helper.createDataFormat().getFormat("dd.mm.yyyy"));
            CellStyle dateTime = wb.createCellStyle();
            dateTime.setDataFormat(helper.createDataFormat().getFormat("dd.mm.yyyy hh:mm"));

            int[] widths = new int[table.headers().size()];
            Row headerRow = sheet.createRow(0);
            for (int c = 0; c < table.headers().size(); c++) {
                Cell cell = headerRow.createCell(c);
                cell.setCellValue(table.headers().get(c));
                cell.setCellStyle(header);
                widths[c] = table.headers().get(c).length();
            }

            int r = 1;
            for (List<Object> values : table.rows()) {
                Row row = sheet.createRow(r++);
                for (int c = 0; c < values.size(); c++) {
                    Object v = values.get(c);
                    if (v == null) {
                        continue;
                    }
                    Cell cell = row.createCell(c);
                    int len;
                    if (v instanceof Number n) {
                        cell.setCellValue(n.doubleValue());
                        len = n.toString().length();
                    } else if (v instanceof LocalDate d) {
                        cell.setCellValue(d);
                        cell.setCellStyle(date);
                        len = 10;
                    } else if (v instanceof OffsetDateTime dt) {
                        cell.setCellValue(dt.toLocalDateTime());
                        cell.setCellStyle(dateTime);
                        len = 16;
                    } else if (v instanceof Boolean b) {
                        cell.setCellValue(b ? "да" : "нет");
                        len = 3;
                    } else {
                        String s = v.toString();
                        cell.setCellValue(s);
                        len = s.length();
                    }
                    if (c < widths.length) {
                        widths[c] = Math.max(widths[c], len);
                    }
                }
            }

            for (int c = 0; c < widths.length; c++) {
                sheet.setColumnWidth(c, (Math.min(widths[c], MAX_COLUMN_CHARS) + 3) * 256);
            }
            sheet.createFreezePane(0, 1);
            if (!table.headers().isEmpty()) {
                sheet.setAutoFilter(new CellRangeAddress(0, Math.max(0, r - 1), 0, table.headers().size() - 1));
            }
            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("Не удалось сформировать Excel-файл", e);
        }
    }
}
