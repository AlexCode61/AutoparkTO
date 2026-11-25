package ru.avtopark.to.realtime;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import ru.avtopark.to.common.NotFoundException;
import ru.avtopark.to.maintenance.MaintenanceChangedEvent;
import ru.avtopark.to.maintenance.MaintenanceService;
import ru.avtopark.to.notification.NotificationCreatedEvent;
import ru.avtopark.to.notification.NotificationDtos;
import ru.avtopark.to.notification.NotificationService;
import ru.avtopark.to.vehicle.VehicleChangedEvent;
import ru.avtopark.to.vehicle.VehicleDeletedEvent;
import ru.avtopark.to.vehicle.VehicleService;

import java.util.Map;

/**
 * Рассылает live-обновления статуса ТО после фиксации транзакции:
 * клиенты получают только реально сохранённые данные.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LiveStatusPublisher {

    private final SimpMessagingTemplate messaging;
    private final VehicleService vehicleService;
    private final MaintenanceService maintenanceService;
    private final NotificationService notificationService;

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onVehicleChanged(VehicleChangedEvent event) {
        try {
            String type = event.stateChanged() ? "SERVICE_STATE_CHANGED" : "VEHICLE_UPDATED";
            send(LiveTopics.VEHICLES, LiveEvent.of(type, event.cause(), vehicleService.get(event.vehicleId())));
        } catch (NotFoundException ignored) {
            // техника удалена до отправки события
        }
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onVehicleDeleted(VehicleDeletedEvent event) {
        send(LiveTopics.VEHICLES, LiveEvent.of("VEHICLE_DELETED", "DELETED",
                Map.of("id", event.vehicleId(), "plateNumber", event.plateNumber())));
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onMaintenanceChanged(MaintenanceChangedEvent event) {
        if ("DELETED".equals(event.action())) {
            send(LiveTopics.MAINTENANCE, LiveEvent.of("MAINTENANCE_DELETED", event.action(),
                    Map.of("id", event.maintenanceId(), "vehicleId", event.vehicleId())));
            return;
        }
        try {
            send(LiveTopics.MAINTENANCE, LiveEvent.of("MAINTENANCE_UPDATED", event.action(),
                    maintenanceService.get(event.maintenanceId())));
        } catch (NotFoundException ignored) {
            // запись удалена до отправки события
        }
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onNotificationCreated(NotificationCreatedEvent event) {
        try {
            NotificationDtos.Response payload = notificationService.get(event.notificationId());
            send(LiveTopics.NOTIFICATIONS, LiveEvent.of("NOTIFICATION_CREATED", payload.type().name(), payload));
        } catch (NotFoundException ignored) {
            // уведомление уже удалено вместе с техникой
        }
    }

    private void send(String topic, LiveEvent<?> event) {
        try {
            messaging.convertAndSend(topic, event);
            log.debug("WS {} → {}", topic, event.type());
        } catch (RuntimeException ex) {
            log.warn("Не удалось отправить live-событие в {}: {}", topic, ex.getMessage());
        }
    }
}
