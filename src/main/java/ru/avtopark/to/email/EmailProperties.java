package ru.avtopark.to.email;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.notifications.email")
public class EmailProperties {

    /** Включить отправку email-уведомлений (нужны настройки spring.mail.*). */
    private boolean enabled = false;

    /** Адрес отправителя. */
    private String from = "avtopark-to@localhost";

    /** Дополнительные получатели (через запятую в переменной окружения). */
    private List<String> recipients = new ArrayList<>();

    /** Отправлять также всем активным пользователям, у которых указан email. */
    private boolean sendToUsers = true;

    /** Префикс темы письма. */
    private String subjectPrefix = "[Автопарк-ТО]";
}
