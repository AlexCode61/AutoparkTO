package ru.avtopark.to.realtime;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/realtime")
@Tag(name = "Live-обновления (WebSocket)", description = "Описание STOMP-топиков для фронтенда")
public class RealtimeInfoController {

    @GetMapping("/info")
    @Operation(summary = "Как подключиться к live-обновлениям",
            description = """
                    Протокол STOMP. Endpoint: `ws://<host>:8080/ws` (нативный WebSocket) или `/ws-sockjs` (SockJS).
                    Аутентификация для подписки не требуется (рассылаются только данные о статусах ТО).

                    Пример (@stomp/stompjs):
                    ```js
                    const client = new Client({ brokerURL: 'ws://localhost:8080/ws' });
                    client.onConnect = () => {
                      client.subscribe('/topic/vehicles', m => console.log(JSON.parse(m.body)));
                    };
                    client.activate();
                    ```
                    Каждое сообщение — объект LiveEvent: `{ type, action, payload, timestamp }`.
                    """)
    public RealtimeInfo info() {
        return new RealtimeInfo("/ws", "/ws-sockjs", List.of(
                new Topic(LiveTopics.VEHICLES,
                        "Изменение карточки/пробега/состояния ТО техники",
                        List.of("VEHICLE_UPDATED", "SERVICE_STATE_CHANGED", "VEHICLE_DELETED"),
                        "VehicleResponse (для VEHICLE_DELETED — {id, plateNumber})"),
                new Topic(LiveTopics.MAINTENANCE,
                        "Создание и смена статуса записей ТО",
                        List.of("MAINTENANCE_UPDATED", "MAINTENANCE_DELETED"),
                        "MaintenanceResponse (для MAINTENANCE_DELETED — {id, vehicleId})"),
                new Topic(LiveTopics.NOTIFICATIONS,
                        "Новые уведомления о приближении/просрочке ТО",
                        List.of("NOTIFICATION_CREATED"),
                        "NotificationResponse")));
    }

    @Schema(name = "RealtimeInfo")
    public record RealtimeInfo(
            @Schema(example = "/ws") String websocketEndpoint,
            @Schema(example = "/ws-sockjs") String sockJsEndpoint,
            List<Topic> topics) {
    }

    @Schema(name = "RealtimeTopic")
    public record Topic(
            @Schema(example = "/topic/vehicles") String destination,
            String description,
            List<String> eventTypes,
            String payload) {
    }
}
