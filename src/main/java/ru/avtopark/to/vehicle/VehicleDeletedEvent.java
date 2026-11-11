package ru.avtopark.to.vehicle;

public record VehicleDeletedEvent(Long vehicleId, String plateNumber) {
}
