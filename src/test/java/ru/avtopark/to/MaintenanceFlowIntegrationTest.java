package ru.avtopark.to;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Сквозной сценарий на настоящем PostgreSQL (Testcontainers).
 * Без Docker тест пропускается автоматически.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"app.maintenance.warn-before-km=1000", "app.maintenance.warn-before-days=14"})
@Testcontainers(disabledWithoutDocker = true)
class MaintenanceFlowIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private TestRestTemplate rest;

    private TestRestTemplate admin() {
        return rest.withBasicAuth("admin", "admin123");
    }

    @Test
    void fullMaintenanceCycle() {
        // 1. карточка техники: до ТО 2000 км — состояние OK
        ResponseEntity<JsonNode> created = admin().postForEntity("/api/vehicles", Map.of(
                "plateNumber", "А100АА95", "brand", "ГАЗ", "model", "Next",
                "currentMileage", 8000, "lastServiceMileage", 0, "serviceIntervalKm", 10000), JsonNode.class);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long id = created.getBody().get("id").asLong();
        assertThat(created.getBody().get("serviceState").asText()).isEqualTo("OK");
        assertThat(created.getBody().get("nextServiceMileage").asInt()).isEqualTo(10000);

        // 2. пробег 9500 — порог предупреждения: запись о предстоящем ТО и уведомление
        JsonNode upcoming = admin().postForObject("/api/vehicles/" + id + "/mileage",
                Map.of("mileage", 9500), JsonNode.class);
        assertThat(upcoming.get("serviceState").asText()).isEqualTo("UPCOMING");

        JsonNode planned = admin().getForObject("/api/maintenance?vehicleId=" + id, JsonNode.class);
        assertThat(planned.get("totalElements").asInt()).isEqualTo(1);
        assertThat(planned.get("content").get(0).get("status").asText()).isEqualTo("PLANNED");
        assertThat(planned.get("content").get(0).get("source").asText()).isEqualTo("AUTO");

        JsonNode notes = admin().getForObject("/api/notifications?vehicleId=" + id, JsonNode.class);
        assertThat(notes.get("totalElements").asInt()).isEqualTo(1);
        assertThat(notes.get("content").get(0).get("type").asText()).isEqualTo("UPCOMING");

        // 3. ровно на пороге (10000) — OVERDUE, уведомление заменено, вторая запись ТО не создаётся
        JsonNode overdue = admin().postForObject("/api/vehicles/" + id + "/mileage",
                Map.of("mileage", 10000), JsonNode.class);
        assertThat(overdue.get("serviceState").asText()).isEqualTo("OVERDUE");
        notes = admin().getForObject("/api/notifications?vehicleId=" + id, JsonNode.class);
        assertThat(notes.get("totalElements").asInt()).isEqualTo(1);
        assertThat(notes.get("content").get(0).get("type").asText()).isEqualTo("OVERDUE");
        planned = admin().getForObject("/api/maintenance?vehicleId=" + id, JsonNode.class);
        assertThat(planned.get("totalElements").asInt()).isEqualTo(1);

        // 4. пробег не может уменьшаться
        ResponseEntity<JsonNode> decreased = admin().postForEntity("/api/vehicles/" + id + "/mileage",
                Map.of("mileage", 9000), JsonNode.class);
        assertThat(decreased.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        // 5. ТО выполнено — состояние OK, уведомления закрыты (R-04)
        ResponseEntity<JsonNode> done = admin().postForEntity("/api/maintenance/completed",
                Map.of("vehicleId", id, "workDescription", "Замена масла"), JsonNode.class);
        assertThat(done.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(done.getBody().get("status").asText()).isEqualTo("DONE");

        JsonNode after = admin().getForObject("/api/vehicles/" + id, JsonNode.class);
        assertThat(after.get("serviceState").asText()).isEqualTo("OK");
        assertThat(after.get("lastServiceMileage").asInt()).isEqualTo(10000);
        notes = admin().getForObject("/api/notifications?vehicleId=" + id, JsonNode.class);
        assertThat(notes.get("totalElements").asInt()).isZero();

        // 6. прогноз и экспорт
        JsonNode forecast = admin().getForObject("/api/forecast/vehicles/" + id, JsonNode.class);
        assertThat(forecast.get("riskLevel").asText()).isEqualTo("LOW");
        ResponseEntity<byte[]> csv = admin().getForEntity("/api/export/vehicles?format=CSV", byte[].class);
        assertThat(csv.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(csv.getHeaders().getContentDisposition().getFilename()).endsWith(".csv");
        ResponseEntity<byte[]> xlsx = admin().getForEntity("/api/export/maintenance?format=XLSX", byte[].class);
        assertThat(xlsx.getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void rolesAreCheckedOnServer() {
        ResponseEntity<JsonNode> user = admin().postForEntity("/api/users", Map.of(
                "username", "disp1", "password", "secret123", "role", "DISPATCHER"), JsonNode.class);
        assertThat(user.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        TestRestTemplate dispatcher = rest.withBasicAuth("disp1", "secret123");
        ResponseEntity<JsonNode> forbidden = dispatcher.postForEntity("/api/vehicles", Map.of(
                "plateNumber", "В200ВВ95", "brand", "Lada", "model", "Vesta",
                "currentMileage", 100, "serviceIntervalDays", 365), JsonNode.class);
        assertThat(forbidden.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);

        assertThat(dispatcher.getForEntity("/api/users", JsonNode.class).getStatusCode())
                .isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(dispatcher.getForEntity("/api/vehicles", JsonNode.class).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        assertThat(rest.getForEntity("/api/vehicles", JsonNode.class).getStatusCode())
                .isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void selfRegistrationCreatesDispatcher() {
        ResponseEntity<JsonNode> reg = rest.postForEntity("/api/auth/register", Map.of(
                "username", "newuser", "password", "secret123", "fullName", "Новый Пользователь"), JsonNode.class);
        assertThat(reg.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(reg.getBody().get("role").asText()).isEqualTo("DISPATCHER");

        JsonNode me = rest.withBasicAuth("newuser", "secret123").getForObject("/api/auth/me", JsonNode.class);
        assertThat(me.get("username").asText()).isEqualTo("newuser");

        ResponseEntity<JsonNode> duplicate = rest.postForEntity("/api/auth/register", Map.of(
                "username", "newuser", "password", "secret123"), JsonNode.class);
        assertThat(duplicate.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void swaggerIsAvailable() {
        ResponseEntity<JsonNode> docs = rest.getForEntity("/v3/api-docs", JsonNode.class);
        assertThat(docs.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(docs.getBody().get("paths").has("/api/vehicles")).isTrue();
        assertThat(docs.getBody().get("components").get("schemas").has("ApiError")).isTrue();
    }
}
