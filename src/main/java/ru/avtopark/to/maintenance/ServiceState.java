package ru.avtopark.to.maintenance;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Состояние ТО техники: OK — в норме; UPCOMING — скоро ТО (сработал порог предупреждения); "
        + "OVERDUE — срок ТО наступил или просрочен")
public enum ServiceState {
    OK,
    UPCOMING,
    OVERDUE
}
