package ru.avtopark.to.vehicle;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Уровень эксплуатационной нагрузки. Коэффициент показывает, во сколько раз
 * износ при такой нагрузке быстрее, чем при нормальной эксплуатации.
 */
@Schema(description = "Нагрузка: LIGHT — лёгкая (0.85), NORMAL — нормальная (1.0), "
        + "HEAVY — тяжёлая (1.3), SEVERE — экстремальная (1.6)")
public enum LoadLevel {
    LIGHT(0.85, "Лёгкая"),
    NORMAL(1.0, "Нормальная"),
    HEAVY(1.3, "Тяжёлая"),
    SEVERE(1.6, "Экстремальная");

    private final double coefficient;
    private final String title;

    LoadLevel(double coefficient, String title) {
        this.coefficient = coefficient;
        this.title = title;
    }

    public double coefficient() {
        return coefficient;
    }

    public String title() {
        return title;
    }
}
