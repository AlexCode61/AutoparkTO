package ru.avtopark.to.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.OffsetDateTime;
import java.util.Map;

@Schema(name = "ApiError", description = "Единый формат ответа об ошибке")
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ApiError(
        @Schema(example = "2026-12-08T12:00:00+03:00") OffsetDateTime timestamp,
        @Schema(example = "400") int status,
        @Schema(example = "Bad Request") String error,
        @Schema(example = "Ошибка валидации запроса") String message,
        @Schema(example = "/api/vehicles") String path,
        @Schema(description = "Ошибки по полям: имя поля → сообщение",
                example = "{\"plateNumber\": \"не должно быть пустым\"}")
        Map<String, String> fieldErrors
) {
}
