package ru.avtopark.to.vehicle;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import ru.avtopark.to.maintenance.ServiceDue;
import ru.avtopark.to.maintenance.ServiceState;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public final class VehicleDtos {

    private VehicleDtos() {
    }

    @Schema(name = "VehicleRequest", description = "Создание/изменение карточки техники. "
            + "Должен быть задан хотя бы один интервал ТО: по км или по дням.")
    public record Request(
            @Schema(description = "Государственный номер", example = "А123ВС95")
            @NotBlank @Size(max = 20) String plateNumber,
            @Schema(example = "КАМАЗ") @NotBlank @Size(max = 60) String brand,
            @Schema(example = "5490") @NotBlank @Size(max = 60) String model,
            @Schema(description = "VIN (17 символов, без I, O, Q)", example = "XTC549005N2512345")
            @Pattern(regexp = "^[A-HJ-NPR-Za-hj-npr-z0-9]{17}$", message = "VIN: 17 символов (латиница без I, O, Q и цифры)")
            String vin,
            @Schema(example = "2022") @Min(1950) @Max(2100) Integer manufactureYear,
            @Schema(description = "Дата начала эксплуатации", example = "2022-03-15")
            @PastOrPresent LocalDate commissioningDate,
            @Schema(description = "Текущий пробег, км", example = "48500")
            @NotNull @PositiveOrZero Integer currentMileage,
            @Schema(description = "Дата последнего ТО (по умолчанию — дата начала эксплуатации или сегодня)",
                    example = "2026-09-01")
            @PastOrPresent LocalDate lastServiceDate,
            @Schema(description = "Пробег на последнем ТО, км (по умолчанию — текущий пробег)", example = "40000")
            @PositiveOrZero Integer lastServiceMileage,
            @Schema(description = "Интервал ТО по пробегу, км", example = "10000")
            @Positive @Max(1_000_000) Integer serviceIntervalKm,
            @Schema(description = "Интервал ТО по времени, дней", example = "180")
            @Positive @Max(3650) Integer serviceIntervalDays,
            @Schema(description = "Уровень нагрузки (по умолчанию NORMAL)", example = "HEAVY")
            LoadLevel loadLevel
    ) {
    }

    @Schema(name = "MileageUpdateRequest", description = "Ввод текущего пробега")
    public record MileageUpdateRequest(
            @Schema(description = "Новый пробег, км (не меньше текущего)", example = "49200")
            @NotNull @PositiveOrZero Integer mileage,
            @Schema(description = "Комментарий", example = "Показания одометра после рейса")
            @Size(max = 255) String note
    ) {
    }

    @Schema(name = "VehicleResponse", description = "Карточка техники с рассчитанным ближайшим ТО")
    public record Response(
            @Schema(example = "1") Long id,
            @Schema(example = "А123ВС95") String plateNumber,
            @Schema(example = "КАМАЗ") String brand,
            @Schema(example = "5490") String model,
            @Schema(example = "XTC549005N2512345") String vin,
            @Schema(example = "2022") Integer manufactureYear,
            @Schema(example = "2022-03-15") LocalDate commissioningDate,
            @Schema(example = "48500") int currentMileage,
            @Schema(example = "2026-09-01") LocalDate lastServiceDate,
            @Schema(example = "40000") int lastServiceMileage,
            @Schema(example = "10000") Integer serviceIntervalKm,
            @Schema(example = "180") Integer serviceIntervalDays,
            LoadLevel loadLevel,
            ServiceState serviceState,
            @Schema(description = "Пробег планового ТО", example = "50000") Integer nextServiceMileage,
            @Schema(description = "Дата планового ТО", example = "2027-02-28") LocalDate nextServiceDate,
            @Schema(description = "Осталось км (отрицательное — перепробег)", example = "1500") Integer remainingKm,
            @Schema(description = "Осталось дней (отрицательное — просрочка)", example = "82") Long remainingDays,
            @Schema(example = "ТО в норме: осталось 1500 км, осталось 82 дн.") String serviceStateReason,
            @Schema(description = "Версия записи (оптимистическая блокировка)", example = "3") Long version,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
        public static Response from(Vehicle v, ServiceDue due) {
            return new Response(v.getId(), v.getPlateNumber(), v.getBrand(), v.getModel(), v.getVin(),
                    v.getManufactureYear(), v.getCommissioningDate(), v.getCurrentMileage(),
                    v.getLastServiceDate(), v.getLastServiceMileage(), v.getServiceIntervalKm(),
                    v.getServiceIntervalDays(), v.getLoadLevel(), due.state(), due.nextServiceMileage(),
                    due.nextServiceDate(), due.remainingKm(), due.remainingDays(), due.reason(),
                    v.getVersion(), v.getCreatedAt(), v.getUpdatedAt());
        }
    }

    @Schema(name = "MileageLogResponse", description = "Запись журнала пробега")
    public record MileageLogResponse(
            @Schema(example = "10") Long id,
            @Schema(example = "49200") int mileage,
            OffsetDateTime recordedAt,
            @Schema(example = "dispatcher") String recordedBy,
            @Schema(example = "Показания одометра после рейса") String note
    ) {
        public static MileageLogResponse from(MileageLog log) {
            return new MileageLogResponse(log.getId(), log.getMileage(), log.getRecordedAt(),
                    log.getRecordedBy(), log.getNote());
        }
    }
}
