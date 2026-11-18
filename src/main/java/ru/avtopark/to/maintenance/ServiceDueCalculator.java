package ru.avtopark.to.maintenance;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import ru.avtopark.to.vehicle.Vehicle;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Расчёт сроков ТО по пробегу и по дате.
 *
 * <p>Правило порога (риск R-01): порог считается <b>включительно</b>.
 * Если пробег равен пробегу планового ТО или сегодня дата планового ТО — состояние OVERDUE
 * («срок наступил»). Аналогично порог предупреждения: остаток ровно warnBeforeKm / warnBeforeDays
 * уже даёт UPCOMING. ТО наступает по тому критерию, который сработает раньше.</p>
 */
@Component
@RequiredArgsConstructor
public class ServiceDueCalculator {

    private final MaintenanceProperties properties;

    public ServiceDue calculate(Vehicle v, LocalDate today) {
        LocalDate lastDate = v.getLastServiceDate() != null ? v.getLastServiceDate() : v.getCommissioningDate();
        return calculate(v.getCurrentMileage(), v.getLastServiceMileage(), lastDate,
                v.getServiceIntervalKm(), v.getServiceIntervalDays(), today);
    }

    public ServiceDue calculate(int currentMileage, int lastServiceMileage, LocalDate lastServiceDate,
                                Integer intervalKm, Integer intervalDays, LocalDate today) {
        Integer nextMileage = null;
        Integer remainingKm = null;
        if (intervalKm != null && intervalKm > 0) {
            nextMileage = lastServiceMileage + intervalKm;
            remainingKm = nextMileage - currentMileage;
        }

        LocalDate nextDate = null;
        Long remainingDays = null;
        if (intervalDays != null && intervalDays > 0 && lastServiceDate != null) {
            nextDate = lastServiceDate.plusDays(intervalDays);
            remainingDays = ChronoUnit.DAYS.between(today, nextDate);
        }

        boolean overdueKm = remainingKm != null && remainingKm <= 0;
        boolean overdueDays = remainingDays != null && remainingDays <= 0;
        boolean soonKm = remainingKm != null && remainingKm <= properties.getWarnBeforeKm();
        boolean soonDays = remainingDays != null && remainingDays <= properties.getWarnBeforeDays();

        ServiceState state;
        if (overdueKm || overdueDays) {
            state = ServiceState.OVERDUE;
        } else if (soonKm || soonDays) {
            state = ServiceState.UPCOMING;
        } else {
            state = ServiceState.OK;
        }

        return new ServiceDue(nextMileage, nextDate, remainingKm, remainingDays, state,
                reason(state, remainingKm, remainingDays));
    }

    private static String reason(ServiceState state, Integer remainingKm, Long remainingDays) {
        List<String> parts = new ArrayList<>();
        if (remainingKm != null) {
            parts.add(remainingKm > 0 ? "осталось " + remainingKm + " км"
                    : remainingKm == 0 ? "достигнут пробег ТО"
                    : "перепробег " + (-remainingKm) + " км");
        }
        if (remainingDays != null) {
            parts.add(remainingDays > 0 ? "осталось " + remainingDays + " дн."
                    : remainingDays == 0 ? "сегодня дата ТО"
                    : "просрочено на " + (-remainingDays) + " дн.");
        }
        if (parts.isEmpty()) {
            return "Интервал ТО не задан";
        }
        String prefix = switch (state) {
            case OVERDUE -> "Срок ТО наступил: ";
            case UPCOMING -> "Скоро ТО: ";
            case OK -> "ТО в норме: ";
        };
        return prefix + String.join(", ", parts);
    }
}
