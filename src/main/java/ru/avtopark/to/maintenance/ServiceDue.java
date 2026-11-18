package ru.avtopark.to.maintenance;

import java.time.LocalDate;

/**
 * Результат расчёта ближайшего ТО.
 *
 * @param nextServiceMileage пробег, при котором нужно ТО (null — интервал по км не задан)
 * @param nextServiceDate    дата, к которой нужно ТО (null — интервал по дням не задан)
 * @param remainingKm        сколько км осталось (отрицательное — перепробег)
 * @param remainingDays      сколько дней осталось (отрицательное — просрочка)
 * @param state              итоговое состояние
 * @param reason             человекочитаемое пояснение
 */
public record ServiceDue(
        Integer nextServiceMileage,
        LocalDate nextServiceDate,
        Integer remainingKm,
        Long remainingDays,
        ServiceState state,
        String reason
) {
}
