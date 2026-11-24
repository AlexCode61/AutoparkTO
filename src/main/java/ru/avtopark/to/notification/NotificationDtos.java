package ru.avtopark.to.notification;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;

public final class NotificationDtos {

    private NotificationDtos() {
    }

    @Schema(name = "NotificationResponse", description = "Уведомление о сроке ТО")
    public record Response(
            @Schema(example = "7") Long id,
            @Schema(example = "1") Long vehicleId,
            @Schema(example = "А123ВС95") String vehiclePlateNumber,
            @Schema(example = "5") Long maintenanceId,
            NotificationType type,
            @Schema(example = "А123ВС95 (КАМАЗ 5490) — Скоро ТО: осталось 800 км") String message,
            boolean read,
            @Schema(description = "Закрыто автоматически (ТО выполнено или срок пересчитан)") boolean resolved,
            boolean emailSent,
            OffsetDateTime createdAt,
            OffsetDateTime resolvedAt
    ) {
        public static Response from(Notification n) {
            return new Response(n.getId(), n.getVehicle().getId(), n.getVehicle().getPlateNumber(),
                    n.getMaintenance() != null ? n.getMaintenance().getId() : null, n.getType(), n.getMessage(),
                    n.isRead(), n.isResolved(), n.isEmailSent(), n.getCreatedAt(), n.getResolvedAt());
        }
    }

    @Schema(name = "NotificationCounters")
    public record Counters(
            @Schema(description = "Непрочитанные активные уведомления", example = "3") long unread
    ) {
    }
}
