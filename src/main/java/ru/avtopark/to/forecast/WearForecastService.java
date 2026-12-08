package ru.avtopark.to.forecast;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.avtopark.to.maintenance.ServiceDue;
import ru.avtopark.to.vehicle.MileageLog;
import ru.avtopark.to.vehicle.MileageLogRepository;
import ru.avtopark.to.vehicle.Vehicle;
import ru.avtopark.to.vehicle.VehicleRepository;
import ru.avtopark.to.vehicle.VehicleService;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class WearForecastService {

    private final VehicleService vehicleService;
    private final VehicleRepository vehicleRepository;
    private final MileageLogRepository mileageLogRepository;
    private final ForecastProperties properties;
    private final Clock clock;

    @Transactional(readOnly = true)
    public WearForecastDto forecast(Long vehicleId) {
        return forecast(vehicleService.load(vehicleId));
    }

    /** Прогноз по всему парку, от наибольшего износа к наименьшему. */
    @Transactional(readOnly = true)
    public List<WearForecastDto> forecastAll(RiskLevel minRisk) {
        return vehicleRepository.findAll().stream()
                .map(this::forecast)
                .filter(f -> minRisk == null || f.riskLevel().ordinal() >= minRisk.ordinal())
                .sorted(Comparator.comparingDouble(WearForecastDto::wearPercent).reversed())
                .toList();
    }

    private WearForecastDto forecast(Vehicle v) {
        LocalDate today = LocalDate.now(clock);
        AvgDaily avg = averageDaily(v, today);
        LocalDate lastServiceDate = v.getLastServiceDate() != null ? v.getLastServiceDate() : v.getCommissioningDate();

        WearCalculator.Result r = WearCalculator.calculate(new WearCalculator.Input(
                v.getCurrentMileage(), v.getLastServiceMileage(), lastServiceDate,
                v.getServiceIntervalKm(), v.getServiceIntervalDays(), v.getLoadLevel(), avg.value(), today));
        ServiceDue due = vehicleService.due(v);

        return new WearForecastDto(v.getId(), v.getPlateNumber(), v.getBrand() + " " + v.getModel(),
                v.getLoadLevel(), r.loadCoefficient(), r.avgDailyKm(), r.effectiveDailyKm(), avg.source(),
                r.kmSinceService(), r.effectiveKmSinceService(), r.daysSinceService(), r.mileageWearPercent(),
                r.timeWearPercent(), r.wearPercent(), r.riskLevel(), r.predictedServiceDate(), r.daysUntilService(),
                r.predictedMileageAtService(), due.state(), due.nextServiceDate(), due.nextServiceMileage(),
                recommendation(r, due));
    }

    /**
     * Среднесуточный пробег: по журналу пробега за последние N дней;
     * если данных мало — по пробегу с последнего ТО; иначе 0.
     */
    private AvgDaily averageDaily(Vehicle v, LocalDate today) {
        ZoneId zone = clock.getZone();
        OffsetDateTime from = today.minusDays(properties.getHistoryDays()).atStartOfDay(zone).toOffsetDateTime();
        List<MileageLog> logs = mileageLogRepository
                .findByVehicleIdAndRecordedAtGreaterThanEqualOrderByRecordedAtAsc(v.getId(), from);
        if (logs.size() >= 2) {
            MileageLog first = logs.get(0);
            MileageLog last = logs.get(logs.size() - 1);
            LocalDate firstDate = first.getRecordedAt().atZoneSameInstant(zone).toLocalDate();
            if (!firstDate.equals(today) && last.getMileage() > first.getMileage()) {
                return new AvgDaily(WearCalculator.averageDailyKm(first.getMileage(), firstDate,
                        v.getCurrentMileage(), today), "MILEAGE_LOG");
            }
        }
        if (v.getLastServiceDate() != null && v.getLastServiceDate().isBefore(today)
                && v.getCurrentMileage() > v.getLastServiceMileage()) {
            return new AvgDaily(WearCalculator.averageDailyKm(v.getLastServiceMileage(), v.getLastServiceDate(),
                    v.getCurrentMileage(), today), "SINCE_LAST_SERVICE");
        }
        return new AvgDaily(0, "NO_DATA");
    }

    private static String recommendation(WearCalculator.Result r, ServiceDue due) {
        String base = switch (r.riskLevel()) {
            case CRITICAL -> "Ресурс до ТО исчерпан с учётом нагрузки — требуется ТО как можно скорее.";
            case HIGH -> "Высокий износ — запланируйте ТО в ближайшее время.";
            case MEDIUM -> "Износ умеренный — держите технику на контроле.";
            case LOW -> "Износ низкий — ТО по регламенту.";
        };
        boolean earlier = r.predictedServiceDate() != null && due.nextServiceDate() != null
                && r.predictedServiceDate().isBefore(due.nextServiceDate());
        if (r.loadCoefficient() > 1.0 && earlier) {
            base += " Из-за повышенной нагрузки прогнозная дата ТО раньше регламентной.";
        }
        if (r.avgDailyKm() == 0) {
            base += " Недостаточно данных о пробеге для прогноза по нагрузке — вносите пробег регулярно.";
        }
        return base;
    }

    private record AvgDaily(double value, String source) {
    }
}
