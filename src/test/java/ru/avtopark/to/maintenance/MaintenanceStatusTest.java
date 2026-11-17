package ru.avtopark.to.maintenance;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.avtopark.to.maintenance.MaintenanceStatus.CANCELLED;
import static ru.avtopark.to.maintenance.MaintenanceStatus.DONE;
import static ru.avtopark.to.maintenance.MaintenanceStatus.IN_PROGRESS;
import static ru.avtopark.to.maintenance.MaintenanceStatus.PLANNED;

class MaintenanceStatusTest {

    @Test
    void allowedTransitions() {
        assertThat(PLANNED.canTransitionTo(IN_PROGRESS)).isTrue();
        assertThat(PLANNED.canTransitionTo(DONE)).isTrue();
        assertThat(PLANNED.canTransitionTo(CANCELLED)).isTrue();
        assertThat(IN_PROGRESS.canTransitionTo(DONE)).isTrue();
        assertThat(IN_PROGRESS.canTransitionTo(CANCELLED)).isTrue();
    }

    @Test
    void forbiddenTransitions() {
        assertThat(IN_PROGRESS.canTransitionTo(PLANNED)).isFalse();
        for (MaintenanceStatus target : MaintenanceStatus.values()) {
            assertThat(DONE.canTransitionTo(target)).isFalse();
            assertThat(CANCELLED.canTransitionTo(target)).isFalse();
        }
    }

    @Test
    void activeStatuses() {
        assertThat(PLANNED.isActive()).isTrue();
        assertThat(IN_PROGRESS.isActive()).isTrue();
        assertThat(DONE.isActive()).isFalse();
        assertThat(CANCELLED.isActive()).isFalse();
    }
}
