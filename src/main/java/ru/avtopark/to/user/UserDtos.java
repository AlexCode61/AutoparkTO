package ru.avtopark.to.user;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.OffsetDateTime;

public final class UserDtos {

    private UserDtos() {
    }

    @Schema(name = "UserCreateRequest", description = "Создание пользователя")
    public record CreateRequest(
            @Schema(example = "ivanov") @NotBlank @Size(min = 3, max = 50)
            @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "только латиница, цифры и . _ -") String username,
            @Schema(example = "secret123") @NotBlank @Size(min = 6, max = 72) String password,
            @Schema(example = "Иванов Иван") @Size(max = 150) String fullName,
            @Schema(example = "ivanov@example.com") @Email @Size(max = 150) String email,
            @NotNull Role role
    ) {
    }

    @Schema(name = "RegisterRequest", description = "Самостоятельная регистрация. Новый пользователь получает роль DISPATCHER.")
    public record RegisterRequest(
            @Schema(example = "petrov") @NotBlank @Size(min = 3, max = 50)
            @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "только латиница, цифры и . _ -") String username,
            @Schema(example = "secret123") @NotBlank @Size(min = 6, max = 72) String password,
            @Schema(example = "Петров Пётр") @Size(max = 150) String fullName,
            @Schema(example = "petrov@example.com") @Email @Size(max = 150) String email
    ) {
    }

    @Schema(name = "UserUpdateRequest", description = "Изменение пользователя; password — только если нужно сменить")
    public record UpdateRequest(
            @Schema(example = "Иванов Иван Иванович") @Size(max = 150) String fullName,
            @Schema(example = "ivanov@example.com") @Email @Size(max = 150) String email,
            @NotNull Role role,
            @Schema(example = "true") @NotNull Boolean enabled,
            @Schema(example = "newSecret123", nullable = true) @Size(min = 6, max = 72) String password
    ) {
    }

    @Schema(name = "UserResponse")
    public record Response(
            @Schema(example = "1") Long id,
            @Schema(example = "admin") String username,
            @Schema(example = "Администратор") String fullName,
            @Schema(example = "admin@example.com") String email,
            Role role,
            boolean enabled,
            OffsetDateTime createdAt
    ) {
        public static Response from(AppUser u) {
            return new Response(u.getId(), u.getUsername(), u.getFullName(), u.getEmail(), u.getRole(),
                    u.isEnabled(), u.getCreatedAt());
        }
    }
}
