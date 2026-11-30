package ru.avtopark.to.maintenance;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import ru.avtopark.to.common.PageResponse;
import ru.avtopark.to.vehicle.VehicleService;

@RestController
@RequiredArgsConstructor
@Tag(name = "Техническое обслуживание")
public class VehicleMaintenanceController {

    private final MaintenanceService maintenanceService;
    private final VehicleService vehicleService;

    @GetMapping("/api/vehicles/{id}/maintenance")
    @Operation(summary = "История ТО техники")
    public PageResponse<MaintenanceDtos.Response> history(
            @PathVariable Long id,
            @ParameterObject @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.DESC)
            Pageable pageable) {
        vehicleService.load(id);
        return PageResponse.of(maintenanceService.search(id, null, null, null, pageable));
    }
}
