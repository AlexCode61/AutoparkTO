package ru.avtopark.to.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.avtopark.to.common.ConflictException;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Аутентификация")
public class AuthController {

    private final UserService userService;
    private final RegistrationProperties registration;

    @GetMapping("/me")
    @Operation(summary = "Текущий пользователь",
            description = "Используется фронтендом для проверки логина/пароля и получения роли. 401 — неверные данные.")
    public UserDtos.Response me(Authentication authentication) {
        return userService.getByUsername(authentication.getName());
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirements
    @Operation(summary = "Регистрация (без авторизации)",
            description = "Создаёт пользователя с ролью DISPATCHER. После регистрации входите с этим логином и паролем "
                    + "(HTTP Basic). Отключается настройкой app.security.registration.enabled=false — тогда 409.")
    public UserDtos.Response register(@Valid @RequestBody UserDtos.RegisterRequest request) {
        if (!registration.isEnabled()) {
            throw new ConflictException("Регистрация отключена. Обратитесь к администратору.");
        }
        return userService.register(request);
    }

    @GetMapping("/registration")
    @SecurityRequirements
    @Operation(summary = "Доступна ли регистрация", description = "Фронтенд показывает кнопку регистрации, если enabled = true")
    public Map<String, Boolean> registrationStatus() {
        return Map.of("enabled", registration.isEnabled());
    }
}
