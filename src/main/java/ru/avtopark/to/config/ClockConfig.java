package ru.avtopark.to.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Единый источник текущего времени. В тестах подменяется фиксированными часами,
 * что позволяет проверять расчёт сроков ТО на граничных датах.
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
