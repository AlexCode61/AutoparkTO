package ru.avtopark.to.vehicle;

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
import ru.avtopark.to.maintenance.ServiceDue;
import ru.avtopark.to.maintenance.ServiceDueCalculator;
import ru.avtopark.to.maintenance.ServiceState;
import ru.avtopark.to.user.CurrentUser;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final MileageLogRepository mileageLogRepository;
    private final ServiceDueCalculator dueCalculator;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    @Transactional(readOnly = true)
    public Page<VehicleDtos.Response> search(String query, ServiceState state, LoadLevel loadLevel, Pageable pageable) {
        Specification<Vehicle> spec = Specification.where(null);
        if (query != null && !query.isBlank()) {
            String like = "%" + query.trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, q, cb) -> cb.or(
                    cb.like(cb.lower(root.<String>get("plateNumber")), like),
                    cb.like(cb.lower(root.<String>get("brand")), like),
                    cb.like(cb.lower(root.<String>get("model")), like),
                    cb.like(cb.lower(root.<String>get("vin")), like)));
        }
        if (state != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("serviceState"), state));
        }
        if (loadLevel != null) {
            spec = spec.and((root, q, cb) -> cb.equal(root.get("loadLevel"), loadLevel));
        }
        LocalDate today = today();
        return vehicleRepository.findAll(spec, pageable).map(v -> toResponse(v, today));
    }

    @Transactional(readOnly = true)
    public List<Vehicle> findAllForExport(ServiceState state) {
        Sort sort = Sort.by("plateNumber");
        return state == null ? vehicleRepository.findAll(sort)
                : vehicleRepository.findAll((root, q, cb) -> cb.equal(root.get("serviceState"), state), sort);
    }

    /** Техника, требующая внимания (скоро ТО или просрочено), отсортирована по срочности. */
    @Transactional(readOnly = true)
    public List<VehicleDtos.Response> findRequiringAttention() {
        LocalDate today = today();
        return vehicleRepository.findByServiceStateIn(EnumSet.of(ServiceState.UPCOMING, ServiceState.OVERDUE))
                .stream()
                .map(v -> toResponse(v, today))
                .sorted(Comparator
                        .comparing((VehicleDtos.Response r) -> r.serviceState() == ServiceState.OVERDUE ? 0 : 1)
                        .thenComparingLong(VehicleService::urgency))
                .toList();
    }

    @Transactional(readOnly = true)
    public VehicleDtos.Response get(Long id) {
        return toResponse(load(id), today());
    }

    @Transactional
    public VehicleDtos.Response create(VehicleDtos.Request req) {
        String plate = normalizePlate(req.plateNumber());
        String vin = normalizeVin(req.vin());
        if (vehicleRepository.existsByPlateNumberIgnoreCase(plate)) {
            throw new ConflictException("Техника с госномером " + plate + " уже существует");
        }
        if (vin != null && vehicleRepository.existsByVinIgnoreCase(vin)) {
            throw new ConflictException("Техника с VIN " + vin + " уже существует");
        }
        Vehicle v = new Vehicle();
        apply(v, req, plate, vin);
        v.setServiceState(ServiceState.OK);
        vehicleRepository.save(v);
        logMileage(v, v.getCurrentMileage(), "Начальный пробег при постановке на учёт");
        ServiceDue due = recalculate(v, null, "CREATED");
        log.info("Добавлена техника {} (id={})", v.displayName(), v.getId());
        return VehicleDtos.Response.from(v, due);
    }

    @Transactional
    public VehicleDtos.Response update(Long id, VehicleDtos.Request req) {
        Vehicle v = load(id);
        String plate = normalizePlate(req.plateNumber());
        String vin = normalizeVin(req.vin());
        if (vehicleRepository.existsByPlateNumberIgnoreCaseAndIdNot(plate, id)) {
            throw new ConflictException("Техника с госномером " + plate + " уже существует");
        }
        if (vin != null && vehicleRepository.existsByVinIgnoreCaseAndIdNot(vin, id)) {
            throw new ConflictException("Техника с VIN " + vin + " уже существует");
        }
        int oldMileage = v.getCurrentMileage();
        ServiceState previous = v.getServiceState();
        apply(v, req, plate, vin);
        if (v.getCurrentMileage() != oldMileage) {
            logMileage(v, v.getCurrentMileage(), "Пробег изменён при редактировании карточки");
        }
        ServiceDue due = recalculate(v, previous, "UPDATED");
        return VehicleDtos.Response.from(v, due);
    }

    @Transactional
    public void delete(Long id) {
        Vehicle v = load(id);
        vehicleRepository.delete(v);
        vehicleRepository.flush();
        events.publishEvent(new VehicleDeletedEvent(id, v.getPlateNumber()));
        log.info("Удалена техника {} (id={})", v.displayName(), id);
    }

    /** Ввод текущего пробега. Пробег не может уменьшаться. */
    @Transactional
    public VehicleDtos.Response updateMileage(Long id, VehicleDtos.MileageUpdateRequest req) {
        Vehicle v = load(id);
        if (req.mileage() < v.getCurrentMileage()) {
            throw new BadRequestException("Новый пробег (" + req.mileage() + " км) меньше текущего ("
                    + v.getCurrentMileage() + " км)");
        }
        ServiceState previous = v.getServiceState();
        v.setCurrentMileage(req.mileage());
        logMileage(v, req.mileage(), req.note());
        ServiceDue due = recalculate(v, previous, "MILEAGE_UPDATED");
        return VehicleDtos.Response.from(v, due);
    }

    @Transactional(readOnly = true)
    public Page<VehicleDtos.MileageLogResponse> mileageHistory(Long id, Pageable pageable) {
        load(id);
        return mileageLogRepository.findByVehicleIdOrderByRecordedAtDesc(id, pageable)
                .map(VehicleDtos.MileageLogResponse::from);
    }

    /**
     * Пересчитывает состояние ТО, сохраняет его в карточке и публикует {@link VehicleChangedEvent}.
     * Подписчики (планирование ТО, уведомления) выполняются в той же транзакции,
     * поэтому состояние карточки, записи ТО и уведомлений всегда согласовано (риск R-04).
     */
    @Transactional
    public ServiceDue recalculate(Vehicle v, ServiceState previous, String cause) {
        ServiceDue due = dueCalculator.calculate(v, today());
        v.setServiceState(due.state());
        events.publishEvent(new VehicleChangedEvent(v.getId(), previous, due.state(), cause));
        return due;
    }

    /** Ежедневный пересчёт: публикует событие только если состояние изменилось. */
    @Transactional
    public int recalculateAll() {
        int changed = 0;
        LocalDate today = today();
        for (Vehicle v : vehicleRepository.findAll()) {
            ServiceState previous = v.getServiceState();
            ServiceDue due = dueCalculator.calculate(v, today);
            if (due.state() != previous) {
                v.setServiceState(due.state());
                events.publishEvent(new VehicleChangedEvent(v.getId(), previous, due.state(), "DAILY_CHECK"));
                changed++;
            }
        }
        return changed;
    }

    @Transactional(readOnly = true)
    public Vehicle load(Long id) {
        return vehicleRepository.findById(id).orElseThrow(() -> NotFoundException.of("Техника", id));
    }

    public ServiceDue due(Vehicle v) {
        return dueCalculator.calculate(v, today());
    }

    public VehicleDtos.Response toResponse(Vehicle v) {
        return toResponse(v, today());
    }

    private VehicleDtos.Response toResponse(Vehicle v, LocalDate today) {
        return VehicleDtos.Response.from(v, dueCalculator.calculate(v, today));
    }

    private void apply(Vehicle v, VehicleDtos.Request req, String plate, String vin) {
        if (req.serviceIntervalKm() == null && req.serviceIntervalDays() == null) {
            throw new BadRequestException("Укажите хотя бы один интервал ТО: serviceIntervalKm или serviceIntervalDays");
        }
        int lastServiceMileage = req.lastServiceMileage() != null ? req.lastServiceMileage() : req.currentMileage();
        if (lastServiceMileage > req.currentMileage()) {
            throw new BadRequestException("Пробег на последнем ТО не может быть больше текущего пробега");
        }
        if (req.commissioningDate() != null && req.lastServiceDate() != null
                && req.lastServiceDate().isBefore(req.commissioningDate())) {
            throw new BadRequestException("Дата последнего ТО не может быть раньше даты начала эксплуатации");
        }
        LocalDate lastServiceDate = req.lastServiceDate() != null ? req.lastServiceDate()
                : req.commissioningDate() != null ? req.commissioningDate()
                : v.getLastServiceDate() != null ? v.getLastServiceDate()
                : today();

        v.setPlateNumber(plate);
        v.setBrand(req.brand().trim());
        v.setModel(req.model().trim());
        v.setVin(vin);
        v.setManufactureYear(req.manufactureYear());
        v.setCommissioningDate(req.commissioningDate());
        v.setCurrentMileage(req.currentMileage());
        v.setLastServiceMileage(lastServiceMileage);
        v.setLastServiceDate(lastServiceDate);
        v.setServiceIntervalKm(req.serviceIntervalKm());
        v.setServiceIntervalDays(req.serviceIntervalDays());
        v.setLoadLevel(req.loadLevel() != null ? req.loadLevel() : LoadLevel.NORMAL);
    }

    private void logMileage(Vehicle v, int mileage, String note) {
        MileageLog entry = new MileageLog();
        entry.setVehicle(v);
        entry.setMileage(mileage);
        entry.setRecordedAt(OffsetDateTime.now(clock));
        entry.setRecordedBy(CurrentUser.username());
        entry.setNote(note);
        mileageLogRepository.save(entry);
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private static long urgency(VehicleDtos.Response r) {
        long km = r.remainingKm() != null ? r.remainingKm() : Long.MAX_VALUE;
        // грубое приведение: 1 день ≈ 100 км, чтобы сравнивать критерии между собой
        long days = r.remainingDays() != null ? r.remainingDays() * 100 : Long.MAX_VALUE;
        return Math.min(km, days);
    }

    private static String normalizePlate(String plate) {
        return plate.trim().replace(" ", "").toUpperCase(Locale.ROOT);
    }

    private static String normalizeVin(String vin) {
        return vin == null || vin.isBlank() ? null : vin.trim().toUpperCase(Locale.ROOT);
    }
}
