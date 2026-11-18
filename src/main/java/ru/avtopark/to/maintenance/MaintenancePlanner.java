package ru.avtopark.to.maintenance;

import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import ru.avtopark.to.vehicle.Vehicle;
import ru.avtopark.to.vehicle.VehicleChangedEvent;
import ru.avtopark.to.vehicle.VehicleService;

/**
 * При достижении порога ТО формирует запись о предстоящем обслуживании.
 * Работает синхронно в транзакции изменения техники.
 */
@Component
@RequiredArgsConstructor
public class MaintenancePlanner {

    private final MaintenanceService maintenanceService;
    private final VehicleService vehicleService;

    @Order(10)
    @EventListener
    public void onVehicleChanged(VehicleChangedEvent event) {
        if (event.currentState() == ServiceState.OK) {
            return;
        }
        Vehicle vehicle = vehicleService.load(event.vehicleId());
        maintenanceService.ensurePlanned(vehicle, vehicleService.due(vehicle));
    }
}
