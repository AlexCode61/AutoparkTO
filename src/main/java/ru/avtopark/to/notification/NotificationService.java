package ru.avtopark.to.notification;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.avtopark.to.common.NotFoundException;
import ru.avtopark.to.maintenance.MaintenanceService;
import ru.avtopark.to.maintenance.ServiceDue;
import ru.avtopark.to.vehicle.Vehicle;
import ru.avtopark.to.vehicle.VehicleChangedEvent;
import ru.avtopark.to.vehicle.VehicleService;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository repository;
    private final VehicleService vehicleService;
    private final MaintenanceService maintenanceService;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    /**
     * Синхронизирует уведомления с текущим состоянием ТО техники в той же транзакции,
     * в которой изменились сроки. Это исключает «устаревшие» предупреждения после выполнения ТО (риск R-04).
     */
    @Order(20)
    @EventListener
    @Transactional
    public void onVehicleChanged(VehicleChangedEvent event) {
        Vehicle vehicle = vehicleService.load(event.vehicleId());
        ServiceDue due = vehicleService.due(vehicle);
        List<Notification> active = repository.findByVehicleIdAndResolvedFalse(vehicle.getId());

        NotificationType required = switch (due.state()) {
            case OK -> null;
            case UPCOMING -> NotificationType.UPCOMING;
            case OVERDUE -> NotificationType.OVERDUE;
        };

        Notification current = null;
        for (Notification n : active) {
            if (n.getType() == required) {
                current = n;
            } else {
                resolve(n);
            }
        }
        if (required == null) {
            return;
        }

        String message = vehicle.displayName() + " — " + due.reason();
        if (current != null) {
            current.setMessage(message); // актуализируем остаток км/дней
            return;
        }
        Notification n = new Notification();
        n.setVehicle(vehicle);
        n.setType(required);
        n.setMessage(message);
        maintenanceService.findActive(vehicle.getId()).ifPresent(n::setMaintenance);
        repository.save(n);
        log.info("Уведомление {} для {}: {}", required, vehicle.getPlateNumber(), message);
        events.publishEvent(new NotificationCreatedEvent(n.getId()));
    }

    @Transactional(readOnly = true)
    public Page<NotificationDtos.Response> search(Boolean unreadOnly, Boolean activeOnly, Long vehicleId,
                                                  NotificationType type, Pageable pageable) {
        Specification<Notification> spec = Specification.where(null);
        if (Boolean.TRUE.equals(unreadOnly)) {
            spec = spec.and((root, q, cb) -> cb.isFalse(root.<Boolean>get("read")));
        }
        if (Boolean.TRUE.equals(activeOnly)) {
            spec = spec.and((root, q, cb) -> cb.isFalse(root.<Boolean>get("resolved")));
        }
        if (vehicleId != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("vehicle").get("id"), vehicleId));
        }
        if (type != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("type"), type));
        }
        return repository.findAll(spec, pageable).map(NotificationDtos.Response::from);
    }

    @Transactional(readOnly = true)
    public NotificationDtos.Counters counters() {
        return new NotificationDtos.Counters(repository.countByReadFalseAndResolvedFalse());
    }

    @Transactional(readOnly = true)
    public NotificationDtos.Response get(Long id) {
        return NotificationDtos.Response.from(load(id));
    }

    @Transactional(readOnly = true)
    public Optional<Notification> findWithVehicle(Long id) {
        Optional<Notification> n = repository.findWithVehicleById(id);
        n.ifPresent(x -> x.getVehicle().getPlateNumber());
        return n;
    }

    @Transactional
    public NotificationDtos.Response markRead(Long id) {
        Notification n = load(id);
        n.setRead(true);
        return NotificationDtos.Response.from(n);
    }

    @Transactional
    public int markAllRead() {
        return repository.markAllRead();
    }

    @Transactional
    public void markEmailSent(Long id) {
        repository.findById(id).ifPresent(n -> n.setEmailSent(true));
    }

    private void resolve(Notification n) {
        n.setResolved(true);
        n.setResolvedAt(OffsetDateTime.now(clock));
    }

    private Notification load(Long id) {
        return repository.findWithVehicleById(id).orElseThrow(() -> NotFoundException.of("Уведомление", id));
    }
}
