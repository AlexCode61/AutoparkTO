package ru.avtopark.to.user;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Создаёт первого администратора, если в базе нет ни одного пользователя.
 * Логин и пароль задаются через app.security.bootstrap-admin.* (или переменные окружения).
 */
@Slf4j
@Component
@Order(1)
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {

    private final AppUserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final BootstrapAdminProperties properties;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (repository.count() > 0) {
            return;
        }
        AppUser admin = new AppUser();
        admin.setUsername(properties.getUsername());
        admin.setPasswordHash(passwordEncoder.encode(properties.getPassword()));
        admin.setFullName("Администратор");
        admin.setEmail(properties.getEmail());
        admin.setRole(Role.ADMIN);
        admin.setEnabled(true);
        repository.save(admin);
        log.warn("Создан администратор по умолчанию '{}'. Смените пароль после первого входа!", properties.getUsername());
    }
}
