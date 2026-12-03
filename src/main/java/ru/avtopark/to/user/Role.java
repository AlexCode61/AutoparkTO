package ru.avtopark.to.user;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Роль пользователя: ADMIN — администратор, DISPATCHER — диспетчер")
public enum Role {
    ADMIN,
    DISPATCHER
}
