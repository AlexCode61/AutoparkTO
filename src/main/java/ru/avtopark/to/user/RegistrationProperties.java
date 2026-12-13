package ru.avtopark.to.user;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.security.registration")
public class RegistrationProperties {

    /** Разрешить самостоятельную регистрацию (новые пользователи получают роль DISPATCHER). */
    private boolean enabled = true;
}
