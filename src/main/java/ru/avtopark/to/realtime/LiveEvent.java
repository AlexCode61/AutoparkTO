package ru.avtopark.to.realtime;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;

@Schema(name = "LiveEvent", description = "Сообщение, рассылаемое по WebSocket")
public record LiveEvent<T>(
        @Schema(example = "VEHICLE_UPDATED") String type,
        @Schema(description = "Причина/действие", example = "MILEAGE_UPDATED") String action,
        T payload,
        OffsetDateTime timestamp
) {
    public static <T> LiveEvent<T> of(String type, String action, T payload) {
        return new LiveEvent<>(type, action, payload, OffsetDateTime.now());
    }
}
