package ru.avtopark.to.maintenance;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Collection;
import java.util.Optional;

public interface MaintenanceRecordRepository extends JpaRepository<MaintenanceRecord, Long>,
        JpaSpecificationExecutor<MaintenanceRecord> {

    Optional<MaintenanceRecord> findFirstByVehicleIdAndStatusIn(Long vehicleId, Collection<MaintenanceStatus> statuses);

    boolean existsByVehicleIdAndStatusIn(Long vehicleId, Collection<MaintenanceStatus> statuses);

    @EntityGraph(attributePaths = "vehicle")
    Optional<MaintenanceRecord> findWithVehicleById(Long id);
}
