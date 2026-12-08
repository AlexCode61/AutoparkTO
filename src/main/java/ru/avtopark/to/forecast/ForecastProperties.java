package ru.avtopark.to.forecast;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.forecast")
public class ForecastProperties {

    /** За сколько последних дней брать журнал пробега для расчёта среднесуточной нагрузки. */
    private int historyDays = 90;
}
