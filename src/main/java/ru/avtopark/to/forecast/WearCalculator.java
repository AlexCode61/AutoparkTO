package ru.avtopark.to.forecast;

import ru.avtopark.to.vehicle.LoadLevel;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Модель износа с учётом нагрузки (чистые функции, без Spring — легко тестировать).
 *
 * <ul>
 *   <li>Эффективный пробег = фактический пробег после ТО × коэффициент нагрузки.</li>
 *   <li>Износ по пробегу = эффективный пробег / интервал ТО (км).</li>
 *   <li>Износ по времени = дней после ТО / интервал ТО (дни).</li>
 *   <li>Итоговый износ = максимум из двух, в процентах.</li>
 *   <li>Прогноз даты: оставшийся эффективный ресурс / (среднесуточный пробег × коэффициент),
 *       но не позже календарной даты ТО.</li>
 * </ul>
 */
public final class WearCalculator {

    private WearCalculator() {
    }

    public record Input(
            int currentMileage,
            int lastServiceMileage,
            LocalDate lastServiceDate,
            Integer intervalKm,
            Integer intervalDays,
            LoadLevel loadLevel,
            double avgDailyKm,
            LocalDate today
    ) {
    }

    public record Result(
            double loadCoefficient,
            double avgDailyKm,
            double effectiveDailyKm,
            int kmSinceService,
            double effectiveKmSinceService,
            long daysSinceService,
            Double mileageWearPercent,
            Double timeWearPercent,
            double wearPercent,
            LocalDate predictedServiceDate,
            Long daysUntilService,
            Integer predictedMileageAtService,
            RiskLevel riskLevel
    ) {
    }

    public static Result calculate(Input in) {
        LoadLevel load = in.loadLevel() != null ? in.loadLevel() : LoadLevel.NORMAL;
        double coefficient = load.coefficient();
        double avgDaily = Math.max(0, in.avgDailyKm());
        double effectiveDaily = avgDaily * coefficient;

        int kmSince = Math.max(0, in.currentMileage() - in.lastServiceMileage());
        double effectiveKm = kmSince * coefficient;
        long daysSince = in.lastServiceDate() != null
                ? Math.max(0, ChronoUnit.DAYS.between(in.lastServiceDate(), in.today())) : 0;

        Double kmWear = null;
        LocalDate kmDate = null;
        if (in.intervalKm() != null && in.intervalKm() > 0) {
            kmWear = effectiveKm / in.intervalKm() * 100.0;
            double remainingEffective = in.intervalKm() - effectiveKm;
            if (remainingEffective <= 0) {
                kmDate = in.today();
            } else if (effectiveDaily > 0) {
                kmDate = in.today().plusDays((long) Math.ceil(remainingEffective / effectiveDaily));
            }
        }

        Double timeWear = null;
        LocalDate timeDate = null;
        if (in.intervalDays() != null && in.intervalDays() > 0 && in.lastServiceDate() != null) {
            timeWear = (double) daysSince / in.intervalDays() * 100.0;
            timeDate = in.lastServiceDate().plusDays(in.intervalDays());
            if (timeDate.isBefore(in.today())) {
                timeDate = in.today();
            }
        }

        double wear = Math.max(kmWear != null ? kmWear : 0, timeWear != null ? timeWear : 0);
        LocalDate predicted = earliest(kmDate, timeDate);
        Long daysUntil = predicted != null ? ChronoUnit.DAYS.between(in.today(), predicted) : null;
        Integer mileageAtService = daysUntil != null
                ? in.currentMileage() + (int) Math.round(avgDaily * daysUntil) : null;

        return new Result(coefficient, round(avgDaily), round(effectiveDaily), kmSince, round(effectiveKm), daysSince,
                kmWear != null ? round(kmWear) : null, timeWear != null ? round(timeWear) : null, round(wear),
                predicted, daysUntil, mileageAtService, RiskLevel.of(wear));
    }

    /** Среднесуточный пробег по двум точкам журнала (не меньше 1 дня между ними). */
    public static double averageDailyKm(int fromMileage, LocalDate fromDate, int toMileage, LocalDate toDate) {
        long days = Math.max(1, ChronoUnit.DAYS.between(fromDate, toDate));
        return Math.max(0, toMileage - fromMileage) / (double) days;
    }

    private static LocalDate earliest(LocalDate a, LocalDate b) {
        if (a == null) {
            return b;
        }
        if (b == null) {
            return a;
        }
        return a.isBefore(b) ? a : b;
    }

    private static double round(double v) {
        return Math.round(v * 10.0) / 10.0;
    }
}
