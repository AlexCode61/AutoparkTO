package ru.avtopark.to.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/** Асинхронная отправка email и live-событий (пул задач настраивается spring.task.execution.*). */
@Configuration
@EnableAsync
public class AsyncConfig {
}
