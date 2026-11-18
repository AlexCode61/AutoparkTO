package ru.avtopark.to.maintenance;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.avtopark.to.common.BadRequestException;
import ru.avtopark.to.common.ConflictException;
import ru.avtopark.to.common.NotFoundException;
import ru.avtopark.to.user.CurrentUser;
import ru.avtopark.to.vehicle.Vehicle;
import ru.avtopark.to.vehicle.VehicleService;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class MaintenanceService {

    private final MaintenanceRecordRepository repository;
    private final VehicleService vehicleService;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    // ---------- чтение ----------

    @Transactional(readOnly = true)
    public Page<MaintenanceDtos.Response> search(Long vehicleId, Collection<MaintenanceStatus> statuses,
                                                 LocalDate from, LocalDate to, Pageable pageable) {
        return repository.findAll(specification(vehicleId, statuses, from, to), pageable)
                .map(MaintenanceDtos.Response::from);
    }

    @Transactional(readOnly = true)
    public List<MaintenanceRecord> findForExport(Long vehicleId, Collection<MaintenanceStatus> statuses,
                                                 LocalDate from, LocalDate to) {
        List<MaintenanceRecord> list = repository.findAll(specification(vehicleId, statuses, from, to),
                Sort.by(Sort.Direction.DESC, "id"));
        list.forEach(r -> r.getVehicle().getPlateNumber()); // инициализация ленивой связи внутри транзакции
        return list;
    }

    @Transactional(readOnly = true)
    public MaintenanceDtos.Response get(Long id) {
        return MaintenanceDtos.Response.from(load(id));
    }

    @Transactional(readOnly = true)
    public Optional<MaintenanceRecord> findActive(Long vehicleId) {
        return repository.findFirstByVehicleIdAndStatusIn(vehicleId, MaintenanceStatus.ACTIVE);
    }

    // ---------- автоматическое планирование ----------

    /**
     * Формирует запись о предстоящем ТО, если сработал порог и активной записи ещё нет.
     * Вызывается синхронно в транзакции изменения техники.
     */
    @Transactional
    public Optional<MaintenanceRecord> ensurePlanned(Vehicle vehicle, ServiceDue due) {
        if (due.state() == ServiceState.OK) {
            return Optional.empty();
        }
        Optional<MaintenanceRecord> active = findActive(vehicle.getId());
        if (active.isPresent()) {
            return active;
        }
        MaintenanceRecord record = new MaintenanceRecord();
        record.setVehicle(vehicle);
        record.setStatus(MaintenanceStatus.PLANNED);
        record.setSource(MaintenanceSource.AUTO);
        record.setDueDate(due.nextServiceDate());
        record.setDueMileage(due.nextServiceMileage());
        record.setWorkDescription("Плановое ТО по регламенту");
        record.setComment(due.reason());
        record.setCreatedBy("system");
        repository.save(record);
        log.info("Сформирована запись о предстоящем ТО id={} для {}", record.getId(), vehicle.displayName());
        publish(record, "AUTO_PLANNED");
        return Optional.of(record);
    }

    // ---------- ручные операции ----------

    @Transactional
    public MaintenanceDtos.Response plan(MaintenanceDtos.PlanRequest req) {
        Vehicle vehicle = vehicleService.load(req.vehicleId());
        if (repository.existsByVehicleIdAndStatusIn(vehicle.getId(), MaintenanceStatus.ACTIVE)) {
            throw new ConflictException("У техники " + vehicle.getPlateNumber()
                    + " уже есть активная запись ТО — измените её или завершите");
        }
        ServiceDue due = vehicleService.due(vehicle);
        MaintenanceRecord record = new MaintenanceRecord();
        record.setVehicle(vehicle);
        record.setStatus(MaintenanceStatus.PLANNED);
        record.setSource(MaintenanceSource.MANUAL);
        record.setDueDate(req.dueDate() != null ? req.dueDate() : due.nextServiceDate());
        record.setDueMileage(req.dueMileage() != null ? req.dueMileage() : due.nextServiceMileage());
        record.setWorkDescription(req.workDescription());
        record.setComment(req.comment());
        record.setCreatedBy(CurrentUser.username());
        repository.save(record);
        publish(record, "PLANNED");
        return MaintenanceDtos.Response.from(record);
    }

    @Transactional
    public MaintenanceDtos.Response update(Long id, MaintenanceDtos.UpdateRequest req) {
        MaintenanceRecord record = load(id);
        if (!record.getStatus().isActive()) {
            throw new ConflictException("Изменять можно только запланированное или выполняемое ТО");
        }
        record.setDueDate(req.dueDate());
        record.setDueMileage(req.dueMileage());
        record.setWorkDescription(req.workDescription());
        record.setComment(req.comment());
        publish(record, "UPDATED");
        return MaintenanceDtos.Response.from(record);
    }

    @Transactional
    public MaintenanceDtos.Response changeStatus(Long id, MaintenanceDtos.StatusRequest req) {
        MaintenanceRecord record = load(id);
        MaintenanceStatus target = req.status();
        if (record.getStatus() == target) {
            return MaintenanceDtos.Response.from(record);
        }
        if (!record.getStatus().canTransitionTo(target)) {
            throw new ConflictException("Недопустимый переход статуса ТО: " + record.getStatus() + " → " + target);
        }
        if (req.workDescription() != null) {
            record.setWorkDescription(req.workDescription());
        }
        if (req.comment() != null) {
            record.setComment(req.comment());
        }
        switch (target) {
            case IN_PROGRESS -> {
                record.setStatus(MaintenanceStatus.IN_PROGRESS);
                record.setStartedAt(OffsetDateTime.now(clock));
                publish(record, "STARTED");
            }
            case CANCELLED -> {
                record.setStatus(MaintenanceStatus.CANCELLED);
                publish(record, "CANCELLED");
            }
            case DONE -> complete(record, req.completedDate(), req.completedMileage());
            default -> throw new BadRequestException("Неподдерживаемый статус " + target);
        }
        return MaintenanceDtos.Response.from(record);
    }

    /** Внесение сведений о выполненном ТО (закрывает активную запись либо создаёт новую). */
    @Transactional
    public MaintenanceDtos.Response registerCompleted(MaintenanceDtos.CompletedRequest req) {
        Vehicle vehicle = vehicleService.load(req.vehicleId());
        MaintenanceRecord record = findActive(vehicle.getId()).orElseGet(() -> {
            MaintenanceRecord r = new MaintenanceRecord();
            r.setVehicle(vehicle);
            r.setStatus(MaintenanceStatus.PLANNED);
            r.setSource(MaintenanceSource.MANUAL);
            r.setCreatedBy(CurrentUser.username());
            return r;
        });
        if (req.workDescription() != null) {
            record.setWorkDescription(req.workDescription());
        }
        if (req.comment() != null) {
            record.setComment(req.comment());
        }
        complete(record, req.completedDate(), req.completedMileage());
        return MaintenanceDtos.Response.from(record);
    }

    @Transactional
    public void delete(Long id) {
        MaintenanceRecord record = load(id);
        Long vehicleId = record.getVehicle().getId();
        repository.delete(record);
        events.publishEvent(new MaintenanceChangedEvent(id, vehicleId, record.getStatus(), "DELETED"));
    }

    // ---------- внутреннее ----------

    private void complete(MaintenanceRecord record, LocalDate completedDate, Integer completedMileage) {
        Vehicle vehicle = record.getVehicle();
        LocalDate today = LocalDate.now(clock);
        LocalDate date = completedDate != null ? completedDate : today;
        int mileage = completedMileage != null ? completedMileage : vehicle.getCurrentMileage();

        if (date.isAfter(today)) {
            throw new BadRequestException("Дата выполнения ТО не может быть в будущем");
        }
        if (mileage < vehicle.getLastServiceMileage()) {
            throw new BadRequestException("Пробег выполнения ТО (" + mileage
                    + " км) меньше пробега предыдущего ТО (" + vehicle.getLastServiceMileage() + " км)");
        }
        if (vehicle.getLastServiceDate() != null && date.isBefore(vehicle.getLastServiceDate())) {
            throw new BadRequestException("Дата выполнения ТО раньше даты предыдущего ТО ("
                    + vehicle.getLastServiceDate() + ")");
        }

        record.setStatus(MaintenanceStatus.DONE);
        record.setCompletedDate(date);
        record.setCompletedMileage(mileage);
        record.setCompletedBy(CurrentUser.username());
        if (record.getWorkDescription() == null || record.getWorkDescription().isBlank()) {
            record.setWorkDescription("Техническое обслуживание");
        }
        repository.save(record);

        ServiceState previous = vehicle.getServiceState();
        if (mileage > vehicle.getCurrentMileage()) {
            vehicle.setCurrentMileage(mileage);
        }
        vehicle.setLastServiceDate(date);
        vehicle.setLastServiceMileage(mileage);
        log.info("ТО id={} выполнено для {} ({} км, {})", record.getId(), vehicle.displayName(), mileage, date);
        publish(record, "COMPLETED");
        // пересчёт сроков: уведомления закрываются в той же транзакции (R-04)
        vehicleService.recalculate(vehicle, previous, "MAINTENANCE_DONE");
    }

    private void publish(MaintenanceRecord record, String action) {
        events.publishEvent(new MaintenanceChangedEvent(record.getId(), record.getVehicle().getId(),
                record.getStatus(), action));
    }

    private MaintenanceRecord load(Long id) {
        return repository.findWithVehicleById(id).orElseThrow(() -> NotFoundException.of("Запись ТО", id));
    }

    private static Specification<MaintenanceRecord> specification(Long vehicleId,
                                                                  Collection<MaintenanceStatus> statuses,
                                                                  LocalDate from, LocalDate to) {
        Specification<MaintenanceRecord> spec = Specification.where(null);
        if (vehicleId != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("vehicle").get("id"), vehicleId));
        }
        if (statuses != null && !statuses.isEmpty()) {
            spec = spec.and((root, q, cb) -> root.get("status").in(statuses));
        }
        if (from != null) {
            spec = spec.and((root, q, cb) -> cb.or(
                    cb.greaterThanOrEqualTo(root.<LocalDate>get("completedDate"), from),
                    cb.and(cb.isNull(root.get("completedDate")),
                            cb.greaterThanOrEqualTo(root.<LocalDate>get("dueDate"), from))));
        }
        if (to != null) {
            spec = spec.and((root, q, cb) -> cb.or(
                    cb.lessThanOrEqualTo(root.<LocalDate>get("completedDate"), to),
                    cb.and(cb.isNull(root.get("completedDate")),
                            cb.lessThanOrEqualTo(root.<LocalDate>get("dueDate"), to))));
        }
        return spec;
    }
}
