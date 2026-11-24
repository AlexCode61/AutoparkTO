package ru.avtopark.to.notification;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.avtopark.to.common.PageResponse;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Tag(name = "Уведомления", description = "Уведомления внутри приложения о приближении и просрочке ТО")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    @Operation(summary = "Список уведомлений", description = "По умолчанию — только активные (не закрытые) уведомления")
    public PageResponse<NotificationDtos.Response> list(
            @Parameter(description = "Только непрочитанные") @RequestParam(defaultValue = "false") boolean unreadOnly,
            @Parameter(description = "Только активные (не закрытые)") @RequestParam(defaultValue = "true") boolean activeOnly,
            @Parameter(description = "ID техники") @RequestParam(required = false) Long vehicleId,
            @Parameter(description = "Тип") @RequestParam(required = false) NotificationType type,
            @ParameterObject @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return PageResponse.of(notificationService.search(unreadOnly, activeOnly, vehicleId, type, pageable));
    }

    @GetMapping("/counters")
    @Operation(summary = "Счётчик непрочитанных", description = "Для бейджа в шапке интерфейса")
    public NotificationDtos.Counters counters() {
        return notificationService.counters();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Уведомление по id")
    public NotificationDtos.Response get(@PathVariable Long id) {
        return notificationService.get(id);
    }

    @PostMapping("/{id}/read")
    @Operation(summary = "Отметить прочитанным")
    public NotificationDtos.Response markRead(@PathVariable Long id) {
        return notificationService.markRead(id);
    }

    @PostMapping("/read-all")
    @Operation(summary = "Отметить все прочитанными")
    public Map<String, Integer> markAllRead() {
        return Map.of("updated", notificationService.markAllRead());
    }
}
