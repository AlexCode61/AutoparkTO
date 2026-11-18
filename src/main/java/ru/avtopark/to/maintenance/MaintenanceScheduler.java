package ru.avtopark.to.maintenance;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ru.avtopark.to.vehicle.VehicleService;

/** Ежедневный пересчёт сроков ТО по датам (пробег не меняется, а дата наступает). */
@Slf4j
@Component
@RequiredArgsConstructor
public class MaintenanceScheduler {

    private final VehicleService vehicleService;

    @Scheduled(cron = "${app.maintenance.check-cron:0 0 6 * * *}")
    public void dailyCheck() {
        int changed = vehicleService.recalculateAll();
        log.info("Ежедневная проверка сроков ТО: изменилось состояние у {} ед. техники", changed);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void checkOnStartup() {
        dailyCheck();
    }
}
