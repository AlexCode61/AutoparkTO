package ru.avtopark.to.maintenance;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.avtopark.to.common.PageResponse;
import ru.avtopark.to.vehicle.VehicleDtos;
import ru.avtopark.to.vehicle.VehicleService;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/maintenance")
@RequiredArgsConstructor
@Tag(name = "Техническое обслуживание", description = "Планирование ТО, смена статусов и журнал выполненных работ")
public class MaintenanceController {

    private final MaintenanceService maintenanceService;
    private final VehicleService vehicleService;

    @GetMapping
    @Operation(summary = "Журнал и план ТО",
            description = "Фильтры: техника, статусы (можно несколько: status=PLANNED&status=IN_PROGRESS), период. "
                    + "Период применяется к дате выполнения, а для невыполненных — к плановой дате.")
    public PageResponse<MaintenanceDtos.Response> list(
            @Parameter(description = "ID техники") @RequestParam(required = false) Long vehicleId,
            @Parameter(description = "Статусы") @RequestParam(required = false) List<MaintenanceStatus> status,
            @Parameter(description = "С даты (yyyy-MM-dd)")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @Parameter(description = "По дату (yyyy-MM-dd)")
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @ParameterObject @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC)
            Pageable pageable) {
        return PageResponse.of(maintenanceService.search(vehicleId, status, from, to, pageable));
    }

    @GetMapping("/upcoming")
    @Operation(summary = "Предстоящие и просроченные ТО",
            description = "Техника в состоянии UPCOMING или OVERDUE, сначала просроченные, затем по срочности")
    public List<VehicleDtos.Response> upcoming() {
        return vehicleService.findRequiringAttention();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Запись ТО по id")
    public MaintenanceDtos.Response get(@PathVariable Long id) {
        return maintenanceService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Запланировать ТО вручную",
            description = "У техники может быть только одна активная запись ТО (PLANNED или IN_PROGRESS) — иначе 409")
    public MaintenanceDtos.Response plan(@Valid @RequestBody MaintenanceDtos.PlanRequest request) {
        return maintenanceService.plan(request);
    }

    @PostMapping("/completed")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Внести выполненное ТО",
            description = "Закрывает активную запись ТО техники (или создаёт новую), обновляет дату и пробег "
                    + "последнего ТО в карточке, пересчитывает сроки и закрывает уведомления")
    public MaintenanceDtos.Response completed(@Valid @RequestBody MaintenanceDtos.CompletedRequest request) {
        return maintenanceService.registerCompleted(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Изменить активную запись ТО")
    public MaintenanceDtos.Response update(@PathVariable Long id,
                                           @Valid @RequestBody MaintenanceDtos.UpdateRequest request) {
        return maintenanceService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Сменить статус ТО",
            description = "PLANNED → IN_PROGRESS | DONE | CANCELLED; IN_PROGRESS → DONE | CANCELLED. "
                    + "При DONE обновляется карточка техники и закрываются уведомления.")
    public MaintenanceDtos.Response changeStatus(@PathVariable Long id,
                                                 @Valid @RequestBody MaintenanceDtos.StatusRequest request) {
        return maintenanceService.changeStatus(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить запись ТО (ADMIN)")
    public void delete(@PathVariable Long id) {
        maintenanceService.delete(id);
    }
}
