package ru.avtopark.to.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import ru.avtopark.to.common.ApiError;

import java.io.IOException;
import java.time.OffsetDateTime;

/**
 * Ролевая модель из ТЗ:
 * ADMIN — пользователи, создание/изменение/удаление техники, удаление записей ТО;
 * DISPATCHER — просмотр, ввод пробега, работа с ТО, уведомления, экспорт.
 * Права проверяются на сервере (риск R-02), а не только в интерфейсе.
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private static final String ADMIN = "ADMIN";
    private static final String DISPATCHER = "DISPATCHER";

    private final ObjectMapper objectMapper;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**",
                                "/ws/**", "/ws-sockjs/**", "/error").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/register").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/registration").permitAll()
                        .requestMatchers("/api/users/**").hasRole(ADMIN)
                        // ввод пробега доступен диспетчеру
                        .requestMatchers(HttpMethod.POST, "/api/vehicles/*/mileage").hasAnyRole(ADMIN, DISPATCHER)
                        // управление карточками техники — только администратор
                        .requestMatchers(HttpMethod.POST, "/api/vehicles", "/api/vehicles/**").hasRole(ADMIN)
                        .requestMatchers(HttpMethod.PUT, "/api/vehicles/**").hasRole(ADMIN)
                        .requestMatchers(HttpMethod.PATCH, "/api/vehicles/**").hasRole(ADMIN)
                        .requestMatchers(HttpMethod.DELETE, "/api/vehicles/**").hasRole(ADMIN)
                        .requestMatchers(HttpMethod.DELETE, "/api/maintenance/**").hasRole(ADMIN)
                        .requestMatchers("/api/**").hasAnyRole(ADMIN, DISPATCHER)
                        .anyRequest().denyAll())
                .httpBasic(basic -> basic.authenticationEntryPoint(this::unauthorized))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(this::unauthorized)
                        .accessDeniedHandler((req, res, e) ->
                                writeError(req, res, HttpStatus.FORBIDDEN, "Недостаточно прав для операции")));
        return http.build();
    }

    /** JSON-ответ 401 без заголовка WWW-Authenticate, чтобы браузер не показывал системное окно логина. */
    private void unauthorized(HttpServletRequest req, HttpServletResponse res,
                              org.springframework.security.core.AuthenticationException e) throws IOException {
        writeError(req, res, HttpStatus.UNAUTHORIZED, "Требуется аутентификация (неверный логин или пароль)");
    }

    private void writeError(HttpServletRequest req, HttpServletResponse res, HttpStatus status, String message)
            throws IOException {
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(res.getOutputStream(), new ApiError(OffsetDateTime.now(), status.value(),
                status.getReasonPhrase(), message, req.getRequestURI(), null));
    }
}
