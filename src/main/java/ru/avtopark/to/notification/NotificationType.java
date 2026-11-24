package ru.avtopark.to.notification;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Тип уведомления: UPCOMING — приближается срок ТО, OVERDUE — срок ТО наступил/просрочен")
public enum NotificationType {
    UPCOMING,
    OVERDUE
}
