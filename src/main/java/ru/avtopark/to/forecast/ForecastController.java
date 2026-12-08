package ru.avtopark.to.forecast;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/forecast")
@RequiredArgsConstructor
@Tag(name = "Прогноз износа", description = """
        Прогноз износа с учётом нагрузки. Эффективный пробег = пробег после ТО × коэффициент нагрузки
        (LIGHT 0.85, NORMAL 1.0, HEAVY 1.3, SEVERE 1.6). Среднесуточный пробег берётся из журнала пробега
        за последние 90 дней. Итоговый износ — максимум из износа по пробегу и по времени.""")
public class ForecastController {

    private final WearForecastService forecastService;

    @GetMapping
    @Operation(summary = "Прогноз по всему парку", description = "Отсортирован по убыванию износа")
    public List<WearForecastDto> all(
            @Parameter(description = "Минимальный уровень риска") @RequestParam(required = false) RiskLevel minRisk) {
        return forecastService.forecastAll(minRisk);
    }

    @GetMapping("/vehicles/{id}")
    @Operation(summary = "Прогноз по единице техники")
    public WearForecastDto byVehicle(@PathVariable Long id) {
        return forecastService.forecast(id);
    }
}
