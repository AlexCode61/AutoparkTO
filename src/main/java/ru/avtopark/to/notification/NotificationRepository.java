package ru.avtopark.to.notification;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long>,
        JpaSpecificationExecutor<Notification> {

    List<Notification> findByVehicleIdAndResolvedFalse(Long vehicleId);

    long countByReadFalseAndResolvedFalse();

    @EntityGraph(attributePaths = {"vehicle", "maintenance"})
    Optional<Notification> findWithVehicleById(Long id);

    @Modifying
    @Query("update Notification n set n.read = true where n.read = false")
    int markAllRead();
}
