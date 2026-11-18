package ru.avtopark.to.maintenance;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.OffsetDateTime;

public final class MaintenanceDtos {

    private MaintenanceDtos() {
    }

    @Schema(name = "MaintenancePlanRequest", description = "Ручное планирование ТО. "
            + "Если dueDate и dueMileage не указаны, они рассчитываются по интервалам техники.")
    public record PlanRequest(
            @Schema(example = "1") @NotNull Long vehicleId,
            @Schema(example = "2026-12-20") LocalDate dueDate,
            @Schema(example = "50000") @PositiveOrZero Integer dueMileage,
            @Schema(example = "ТО-2: замена масла, фильтров, проверка тормозной системы") @Size(max = 500)
            String workDescription,
            @Schema(example = "Записаться в сервис на утро") @Size(max = 2000) String comment
    ) {
    }

    @Schema(name = "MaintenanceUpdateRequest", description = "Изменение активной записи ТО")
    public record UpdateRequest(
            @Schema(example = "2026-12-22") LocalDate dueDate,
            @Schema(example = "50000") @PositiveOrZero Integer dueMileage,
            @Schema(example = "ТО-2") @Size(max = 500) String workDescription,
            @Schema(example = "Перенесено по просьбе водителя") @Size(max = 2000) String comment
    ) {
    }

    @Schema(name = "MaintenanceStatusRequest", description = "Смена статуса ТО. "
            + "Для DONE можно передать дату, пробег и описание работ (по умолчанию — сегодня и текущий пробег).")
    public record StatusRequest(
            @NotNull MaintenanceStatus status,
            @Schema(example = "2026-12-08") @PastOrPresent LocalDate completedDate,
            @Schema(example = "49800") @PositiveOrZero Integer completedMileage,
            @Schema(example = "Замена масла и фильтров") @Size(max = 500) String workDescription,
            @Schema(example = "Без замечаний") @Size(max = 2000) String comment
    ) {
    }

    @Schema(name = "MaintenanceCompletedRequest", description = "Внесение сведений о выполненном ТО. "
            + "Если у техники есть активная запись ТО, она закрывается; иначе создаётся новая запись со статусом DONE.")
    public record CompletedRequest(
            @Schema(example = "1") @NotNull Long vehicleId,
            @Schema(example = "2026-12-08") @PastOrPresent LocalDate completedDate,
            @Schema(example = "49800") @PositiveOrZero Integer completedMileage,
            @Schema(example = "Замена масла, фильтров, свечей") @Size(max = 500) String workDescription,
            @Schema(example = "Следующее ТО — по регламенту") @Size(max = 2000) String comment
    ) {
    }

    @Schema(name = "MaintenanceResponse", description = "Запись ТО")
    public record Response(
            @Schema(example = "5") Long id,
            @Schema(example = "1") Long vehicleId,
            @Schema(example = "А123ВС95") String vehiclePlateNumber,
            @Schema(example = "КАМАЗ 5490") String vehicleName,
            MaintenanceStatus status,
            MaintenanceSource source,
            @Schema(example = "2027-02-28") LocalDate dueDate,
            @Schema(example = "50000") Integer dueMileage,
            OffsetDateTime startedAt,
            @Schema(example = "2026-12-08") LocalDate completedDate,
            @Schema(example = "49800") Integer completedMileage,
            @Schema(example = "Замена масла и фильтров") String workDescription,
            String comment,
            @Schema(example = "system") String createdBy,
            @Schema(example = "dispatcher") String completedBy,
            Long version,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt
    ) {
        public static Response from(MaintenanceRecord r) {
            return new Response(r.getId(), r.getVehicle().getId(), r.getVehicle().getPlateNumber(),
                    r.getVehicle().getBrand() + " " + r.getVehicle().getModel(), r.getStatus(), r.getSource(),
                    r.getDueDate(), r.getDueMileage(), r.getStartedAt(), r.getCompletedDate(),
                    r.getCompletedMileage(), r.getWorkDescription(), r.getComment(), r.getCreatedBy(),
                    r.getCompletedBy(), r.getVersion(), r.getCreatedAt(), r.getUpdatedAt());
        }
    }
}
