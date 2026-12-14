package ru.avtopark.to.forecast;

import org.junit.jupiter.api.Test;
import ru.avtopark.to.vehicle.LoadLevel;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class WearCalculatorTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 8);

    private static WearCalculator.Result calc(int current, int lastMileage, int daysAgo, Integer intervalKm,
                                              Integer intervalDays, LoadLevel load, double avgDaily) {
        return WearCalculator.calculate(new WearCalculator.Input(current, lastMileage, TODAY.minusDays(daysAgo),
                intervalKm, intervalDays, load, avgDaily, TODAY));
    }

    @Test
    void normalLoadWearEqualsShareOfInterval() {
        WearCalculator.Result r = calc(45_000, 40_000, 50, 10_000, null, LoadLevel.NORMAL, 100);
        assertThat(r.mileageWearPercent()).isEqualTo(50.0);
        assertThat(r.wearPercent()).isEqualTo(50.0);
        assertThat(r.riskLevel()).isEqualTo(RiskLevel.LOW);
        // осталось 5000 км при 100 км/сутки → 50 дней
        assertThat(r.predictedServiceDate()).isEqualTo(TODAY.plusDays(50));
        assertThat(r.predictedMileageAtService()).isEqualTo(50_000);
    }

    @Test
    void heavyLoadAcceleratesWearAndBringsServiceEarlier() {
        WearCalculator.Result normal = calc(45_000, 40_000, 50, 10_000, null, LoadLevel.NORMAL, 100);
        WearCalculator.Result heavy = calc(45_000, 40_000, 50, 10_000, null, LoadLevel.HEAVY, 100);
        assertThat(heavy.wearPercent()).isEqualTo(65.0);
        assertThat(heavy.riskLevel()).isEqualTo(RiskLevel.MEDIUM);
        assertThat(heavy.predictedServiceDate()).isBefore(normal.predictedServiceDate());
    }

    @Test
    void timeWearWinsWhenVehicleStandsStill() {
        WearCalculator.Result r = calc(40_100, 40_000, 170, 10_000, 180, LoadLevel.NORMAL, 0);
        assertThat(r.timeWearPercent()).isEqualTo(94.4);
        assertThat(r.wearPercent()).isEqualTo(94.4);
        assertThat(r.riskLevel()).isEqualTo(RiskLevel.HIGH);
        assertThat(r.predictedServiceDate()).isEqualTo(TODAY.plusDays(10));
    }

    @Test
    void exhaustedResourceIsCriticalAndDueToday() {
        WearCalculator.Result r = calc(48_000, 40_000, 30, 10_000, null, LoadLevel.SEVERE, 200);
        assertThat(r.wearPercent()).isEqualTo(128.0);
        assertThat(r.riskLevel()).isEqualTo(RiskLevel.CRITICAL);
        assertThat(r.predictedServiceDate()).isEqualTo(TODAY);
        assertThat(r.daysUntilService()).isZero();
    }

    @Test
    void averageDailyKmNeverDividesByZero() {
        assertThat(WearCalculator.averageDailyKm(1000, TODAY, 1500, TODAY)).isEqualTo(500.0);
        assertThat(WearCalculator.averageDailyKm(1000, TODAY.minusDays(10), 2000, TODAY)).isEqualTo(100.0);
    }
}
