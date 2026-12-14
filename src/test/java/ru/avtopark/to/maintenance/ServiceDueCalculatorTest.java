package ru.avtopark.to.maintenance;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** Граничные случаи расчёта сроков ТО (риск R-01: «равенство порогу»). */
class ServiceDueCalculatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);

    private ServiceDueCalculator calculator;

    @BeforeEach
    void setUp() {
        MaintenanceProperties props = new MaintenanceProperties();
        props.setWarnBeforeKm(1000);
        props.setWarnBeforeDays(14);
        calculator = new ServiceDueCalculator(props);
    }

    @Test
    @DisplayName("Далеко до ТО — OK")
    void ok() {
        ServiceDue due = calculator.calculate(42_000, 40_000, TODAY.minusDays(30), 10_000, 365, TODAY);
        assertThat(due.state()).isEqualTo(ServiceState.OK);
        assertThat(due.nextServiceMileage()).isEqualTo(50_000);
        assertThat(due.remainingKm()).isEqualTo(8_000);
        assertThat(due.nextServiceDate()).isEqualTo(TODAY.minusDays(30).plusDays(365));
    }

    @Test
    @DisplayName("Пробег ровно на пороге ТО — OVERDUE (порог включительно)")
    void mileageExactlyAtThreshold() {
        ServiceDue due = calculator.calculate(50_000, 40_000, TODAY.minusDays(30), 10_000, null, TODAY);
        assertThat(due.remainingKm()).isZero();
        assertThat(due.state()).isEqualTo(ServiceState.OVERDUE);
    }

    @Test
    @DisplayName("За 1 км до порога — UPCOMING, не OVERDUE")
    void oneKmBeforeThreshold() {
        ServiceDue due = calculator.calculate(49_999, 40_000, TODAY.minusDays(30), 10_000, null, TODAY);
        assertThat(due.state()).isEqualTo(ServiceState.UPCOMING);
    }

    @Test
    @DisplayName("Остаток ровно warnBeforeKm — уже UPCOMING")
    void warnKmExactly() {
        ServiceDue due = calculator.calculate(49_000, 40_000, TODAY.minusDays(30), 10_000, null, TODAY);
        assertThat(due.remainingKm()).isEqualTo(1000);
        assertThat(due.state()).isEqualTo(ServiceState.UPCOMING);
    }

    @Test
    @DisplayName("Остаток warnBeforeKm + 1 — ещё OK")
    void warnKmPlusOne() {
        ServiceDue due = calculator.calculate(48_999, 40_000, TODAY.minusDays(30), 10_000, null, TODAY);
        assertThat(due.state()).isEqualTo(ServiceState.OK);
    }

    @Test
    @DisplayName("Сегодня дата ТО — OVERDUE")
    void dateExactlyToday() {
        ServiceDue due = calculator.calculate(1_000, 0, TODAY.minusDays(180), null, 180, TODAY);
        assertThat(due.remainingDays()).isZero();
        assertThat(due.state()).isEqualTo(ServiceState.OVERDUE);
    }

    @Test
    @DisplayName("Остаток ровно warnBeforeDays — UPCOMING; на день больше — OK")
    void warnDaysBoundary() {
        assertThat(calculator.calculate(0, 0, TODAY.minusDays(166), null, 180, TODAY).state())
                .isEqualTo(ServiceState.UPCOMING);
        assertThat(calculator.calculate(0, 0, TODAY.minusDays(165), null, 180, TODAY).state())
                .isEqualTo(ServiceState.OK);
    }

    @Test
    @DisplayName("Срабатывает критерий, наступивший раньше: дата просрочена при запасе по км")
    void earliestCriterionWins() {
        ServiceDue due = calculator.calculate(41_000, 40_000, TODAY.minusDays(200), 10_000, 180, TODAY);
        assertThat(due.remainingKm()).isEqualTo(9_000);
        assertThat(due.remainingDays()).isEqualTo(-20);
        assertThat(due.state()).isEqualTo(ServiceState.OVERDUE);
    }

    @Test
    @DisplayName("Перепробег даёт отрицательный остаток")
    void overrun() {
        ServiceDue due = calculator.calculate(51_500, 40_000, TODAY, 10_000, null, TODAY);
        assertThat(due.remainingKm()).isEqualTo(-1_500);
        assertThat(due.reason()).contains("перепробег 1500 км");
    }

    @Test
    @DisplayName("Без интервалов — OK, без дат и пробегов")
    void noIntervals() {
        ServiceDue due = calculator.calculate(10_000, 0, TODAY, null, null, TODAY);
        assertThat(due.state()).isEqualTo(ServiceState.OK);
        assertThat(due.nextServiceMileage()).isNull();
        assertThat(due.nextServiceDate()).isNull();
    }
}
