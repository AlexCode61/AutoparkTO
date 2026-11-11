package ru.avtopark.to.config;

import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.avtopark.to.common.ApiError;

import java.util.Map;

@Configuration
public class OpenApiConfig {

    public static final String BASIC_AUTH = "basicAuth";
    private static final String API_ERROR_REF = "#/components/schemas/ApiError";

    @Bean
    public OpenAPI avtoparkOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Автопарк-ТО API")
                        .version("1.0.0")
                        .description("""
                                REST API веб-приложения «Автопарк-ТО»: карточки техники, учёт пробега,
                                планирование и журнал технического обслуживания, уведомления (в приложении и по email),
                                прогноз износа с учётом нагрузки, экспорт в Excel/CSV.

                                **Авторизация:** HTTP Basic. Нажмите *Authorize* и введите логин/пароль
                                (по умолчанию `admin` / `admin123`, в профиле `demo` также `dispatcher` / `dispatcher123`).

                                **Live-обновления:** STOMP over WebSocket, endpoint `/ws` (или `/ws-sockjs` для SockJS).
                                Описание топиков — `GET /api/realtime/info`.
                                """)
                        .contact(new Contact().name("Команда Автопарк-ТО")))
                .components(new Components()
                        .addSecuritySchemes(BASIC_AUTH, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("basic")
                                .description("Логин и пароль пользователя системы"))
                )
                .addSecurityItem(new SecurityRequirement().addList(BASIC_AUTH))
                ;
    }

    /**
     * Добавляет во все операции стандартные ответы об ошибках со схемой {@link ApiError},
     * чтобы фронтенд видел формат ошибок прямо в Swagger.
     */
    @Bean
    @SuppressWarnings("rawtypes")
    public OpenApiCustomizer errorResponsesCustomizer() {
        return openApi -> {
            Map<String, Schema> schemas = ModelConverters.getInstance().read(ApiError.class);
            if (openApi.getComponents() == null) {
                openApi.setComponents(new Components());
            }
            schemas.forEach(openApi.getComponents()::addSchemas);
            if (openApi.getPaths() == null) {
                return;
            }
            openApi.getPaths().values().forEach(pathItem -> pathItem.readOperations().forEach(operation -> {
                ApiResponses responses = operation.getResponses();
                if (responses == null) {
                    responses = new ApiResponses();
                    operation.setResponses(responses);
                }
                addIfAbsent(responses, "400", "Ошибка валидации или некорректный запрос");
                addIfAbsent(responses, "401", "Требуется аутентификация");
                addIfAbsent(responses, "403", "Недостаточно прав для операции");
                addIfAbsent(responses, "404", "Объект не найден");
                addIfAbsent(responses, "409", "Конфликт состояния данных");
                addIfAbsent(responses, "500", "Внутренняя ошибка сервера");
            }));
        };
    }

    private static void addIfAbsent(ApiResponses responses, String code, String description) {
        if (responses.containsKey(code)) {
            return;
        }
        responses.addApiResponse(code, new ApiResponse()
                .description(description)
                .content(new Content().addMediaType(
                        org.springframework.http.MediaType.APPLICATION_JSON_VALUE,
                        new MediaType().schema(new Schema<ApiError>().$ref(API_ERROR_REF)))));
    }
}
