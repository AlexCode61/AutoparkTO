package ru.avtopark.to.vehicle;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.avtopark.to.common.PageResponse;
import ru.avtopark.to.maintenance.ServiceState;

@RestController
@RequestMapping("/api/vehicles")
@RequiredArgsConstructor
@Tag(name = "Техника", description = "Карточки техники и учёт пробега")
public class VehicleController {

    private final VehicleService vehicleService;

    @GetMapping
    @Operation(summary = "Список техники",
            description = "Поиск по госномеру, марке, модели, VIN; фильтры по состоянию ТО и нагрузке. "
                    + "Сортировка: sort=plateNumber,asc | currentMileage,desc | serviceState ...")
    public PageResponse<VehicleDtos.Response> list(
            @Parameter(description = "Строка поиска") @RequestParam(required = false) String q,
            @Parameter(description = "Состояние ТО") @RequestParam(required = false) ServiceState state,
            @Parameter(description = "Уровень нагрузки") @RequestParam(required = false) LoadLevel loadLevel,
            @ParameterObject @PageableDefault(size = 20, sort = "plateNumber", direction = Sort.Direction.ASC)
            Pageable pageable) {
        return PageResponse.of(vehicleService.search(q, state, loadLevel, pageable));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Карточка техники", description = "Включает рассчитанные дату/пробег ближайшего ТО и остаток")
    public VehicleDtos.Response get(@PathVariable Long id) {
        return vehicleService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Добавить технику (ADMIN)",
            description = "Если пробег уже достиг порога предупреждения, автоматически создаётся запись о предстоящем ТО "
                    + "и уведомление.")
    public VehicleDtos.Response create(@Valid @RequestBody VehicleDtos.Request request) {
        return vehicleService.create(request);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Изменить карточку техники (ADMIN)")
    public VehicleDtos.Response update(@PathVariable Long id, @Valid @RequestBody VehicleDtos.Request request) {
        return vehicleService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Удалить технику (ADMIN)", description = "Удаляет также журнал пробега, записи ТО и уведомления")
    public void delete(@PathVariable Long id) {
        vehicleService.delete(id);
    }

    @PostMapping("/{id}/mileage")
    @Operation(summary = "Ввести текущий пробег (ADMIN, DISPATCHER)",
            description = "Пробег не может уменьшаться. При достижении порога формируется запись о предстоящем ТО, "
                    + "уведомление (в приложении и по email) и live-событие по WebSocket.")
    public VehicleDtos.Response updateMileage(@PathVariable Long id,
                                             @Valid @RequestBody VehicleDtos.MileageUpdateRequest request) {
        return vehicleService.updateMileage(id, request);
    }

    @GetMapping("/{id}/mileage")
    @Operation(summary = "Журнал пробега", description = "От новых записей к старым")
    public PageResponse<VehicleDtos.MileageLogResponse> mileageHistory(
            @PathVariable Long id,
            @ParameterObject @PageableDefault(size = 50) Pageable pageable) {
        return PageResponse.of(vehicleService.mileageHistory(id, pageable));
    }
}
