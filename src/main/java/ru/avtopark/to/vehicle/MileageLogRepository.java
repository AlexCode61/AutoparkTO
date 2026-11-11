package ru.avtopark.to.vehicle;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.List;

public interface MileageLogRepository extends JpaRepository<MileageLog, Long> {

    Page<MileageLog> findByVehicleIdOrderByRecordedAtDesc(Long vehicleId, Pageable pageable);

    List<MileageLog> findByVehicleIdAndRecordedAtGreaterThanEqualOrderByRecordedAtAsc(Long vehicleId,
                                                                                      OffsetDateTime from);

    @Modifying
    @Query("delete from MileageLog m where m.vehicle.id = :vehicleId")
    void deleteByVehicleId(@Param("vehicleId") Long vehicleId);
}
