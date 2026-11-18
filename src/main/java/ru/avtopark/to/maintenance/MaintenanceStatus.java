package ru.avtopark.to.maintenance;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.EnumSet;
import java.util.Set;

@Schema(description = "Статус записи ТО: PLANNED — запланировано, IN_PROGRESS — выполняется, "
        + "DONE — выполнено, CANCELLED — отменено")
public enum MaintenanceStatus {
    PLANNED,
    IN_PROGRESS,
    DONE,
    CANCELLED;

    public static final Set<MaintenanceStatus> ACTIVE = EnumSet.of(PLANNED, IN_PROGRESS);

    public boolean isActive() {
        return ACTIVE.contains(this);
    }

    /** Допустимые переходы: PLANNED → IN_PROGRESS | DONE | CANCELLED; IN_PROGRESS → DONE | CANCELLED. */
    public boolean canTransitionTo(MaintenanceStatus target) {
        return switch (this) {
            case PLANNED -> target == IN_PROGRESS || target == DONE || target == CANCELLED;
            case IN_PROGRESS -> target == DONE || target == CANCELLED;
            case DONE, CANCELLED -> false;
        };
    }
}
