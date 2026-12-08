package ru.avtopark.to.forecast;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Уровень риска по износу: LOW < 60%, MEDIUM 60–85%, HIGH 85–100%, CRITICAL ≥ 100%")
public enum RiskLevel {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL;

    public static RiskLevel of(double wearPercent) {
        if (wearPercent >= 100) {
            return CRITICAL;
        }
        if (wearPercent >= 85) {
            return HIGH;
        }
        if (wearPercent >= 60) {
            return MEDIUM;
        }
        return LOW;
    }
}
