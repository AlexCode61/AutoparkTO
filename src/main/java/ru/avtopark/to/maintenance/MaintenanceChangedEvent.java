package ru.avtopark.to.maintenance;

/** Публикуется при создании записи ТО или смене её статуса/данных. */
public record MaintenanceChangedEvent(Long maintenanceId, Long vehicleId, MaintenanceStatus status, String action) {
}
