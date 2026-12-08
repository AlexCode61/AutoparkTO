package ru.avtopark.to.export;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.avtopark.to.maintenance.MaintenanceStatus;
import ru.avtopark.to.maintenance.ServiceState;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/export")
@RequiredArgsConstructor
@Tag(name = "Экспорт", description = "Выгрузка списков в Excel (XLSX) или CSV")
public class ExportController {

    private final ExportService exportService;

    @GetMapping("/vehicles")
    @Operation(summary = "Экспорт списка техники",
            description = "Карточки техники с рассчитанными сроками ТО. Файл отдаётся как вложение.")
    @ApiResponse(responseCode = "200", description = "Файл",
            content = {
                    @Content(mediaType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            schema = @Schema(type = "string", format = "binary")),
                    @Content(mediaType = "text/csv", schema = @Schema(type = "string", format = "binary"))})
    public ResponseEntity<byte[]> vehicles(
            @Parameter(description = "Формат файла") @RequestParam(defaultValue = "XLSX") ExportFormat format,
            @Parameter(description = "Только с этим состоянием ТО") @RequestParam(required = false) ServiceState state) {
        return toResponse(exportService.vehicles(format, state));
    }

    @GetMapping("/maintenance")
    @Operation(summary = "Экспорт журнала ТО", description = "Те же фильтры, что и у GET /api/maintenance")
    @ApiResponse(responseCode = "200", description = "Файл",
            content = {
                    @Content(mediaType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            schema = @Schema(type = "string", format = "binary")),
                    @Content(mediaType = "text/csv", schema = @Schema(type = "string", format = "binary"))})
    public ResponseEntity<byte[]> maintenance(
            @Parameter(description = "Формат файла") @RequestParam(defaultValue = "XLSX") ExportFormat format,
            @Parameter(description = "ID техники") @RequestParam(required = false) Long vehicleId,
            @Parameter(description = "Статусы") @RequestParam(required = false) List<MaintenanceStatus> status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return toResponse(exportService.maintenance(format, vehicleId, status, from, to));
    }

    private static ResponseEntity<byte[]> toResponse(ExportService.ExportFile file) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(file.fileName(), StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType(file.contentType()))
                .contentLength(file.content().length)
                .body(file.content());
    }
}
