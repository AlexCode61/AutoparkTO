package ru.avtopark.to.maintenance;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.maintenance")
public class MaintenanceProperties {

    /** За сколько км до порога ТО считать «скоро ТО». */
    private int warnBeforeKm = 1000;

    /** За сколько дней до даты ТО считать «скоро ТО». */
    private int warnBeforeDays = 14;

    /** Cron ежедневного пересчёта сроков по датам. */
    private String checkCron = "0 0 6 * * *";
}
