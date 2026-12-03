package ru.avtopark.to.user;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.security.bootstrap-admin")
public class BootstrapAdminProperties {

    /** Логин первого администратора. */
    private String username = "admin";
    /** Пароль первого администратора (смените в production). */
    private String password = "admin123";
    /** Email администратора для уведомлений (необязательно). */
    private String email;
}
