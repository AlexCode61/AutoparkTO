package ru.avtopark.to.forecast;

import io.swagger.v3.oas.annotations.media.Schema;
import ru.avtopark.to.maintenance.ServiceState;
import ru.avtopark.to.vehicle.LoadLevel;

import java.time.LocalDate;

@Schema(name = "WearForecast", description = "Прогноз износа и даты следующего ТО с учётом нагрузки")
public record WearForecastDto(
        @Schema(example = "1") Long vehicleId,
        @Schema(example = "А123ВС95") String plateNumber,
        @Schema(example = "КАМАЗ 5490") String vehicleName,
        LoadLevel loadLevel,
        @Schema(description = "Коэффициент нагрузки", example = "1.3") double loadCoefficient,
        @Schema(description = "Среднесуточный пробег, км", example = "120.5") double avgDailyKm,
        @Schema(description = "Эффективная суточная нагрузка (пробег × коэффициент), км", example = "156.7")
        double effectiveDailyKm,
        @Schema(description = "Как получен среднесуточный пробег", example = "MILEAGE_LOG")
        String avgDailySource,
        @Schema(description = "Пробег после последнего ТО, км", example = "8500") int kmSinceService,
        @Schema(description = "Эффективный пробег после ТО, км", example = "11050.0") double effectiveKmSinceService,
        @Schema(description = "Дней после последнего ТО", example = "98") long daysSinceService,
        @Schema(description = "Износ по пробегу, %", example = "110.5") Double mileageWearPercent,
        @Schema(description = "Износ по времени, %", example = "54.4") Double timeWearPercent,
        @Schema(description = "Итоговый износ, %", example = "110.5") double wearPercent,
        RiskLevel riskLevel,
        @Schema(description = "Прогнозная дата ТО с учётом нагрузки", example = "2026-12-08") LocalDate predictedServiceDate,
        @Schema(description = "Дней до прогнозного ТО", example = "0") Long daysUntilService,
        @Schema(description = "Ожидаемый пробег к моменту ТО", example = "48500") Integer predictedMileageAtService,
        @Schema(description = "Регламентное состояние ТО (без учёта нагрузки)") ServiceState regulatoryState,
        @Schema(description = "Регламентная дата ТО", example = "2027-02-28") LocalDate regulatoryServiceDate,
        @Schema(description = "Регламентный пробег ТО", example = "50000") Integer regulatoryServiceMileage,
        @Schema(example = "Высокая нагрузка: рекомендуется провести ТО раньше регламента") String recommendation
) {
}
