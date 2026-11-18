package ru.avtopark.to.maintenance;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Источник записи ТО: AUTO — сформирована системой при достижении порога, MANUAL — вручную")
public enum MaintenanceSource {
    AUTO,
    MANUAL
}
