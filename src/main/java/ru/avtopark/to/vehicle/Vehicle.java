package ru.avtopark.to.vehicle;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;
import ru.avtopark.to.maintenance.ServiceState;

import java.time.LocalDate;
import java.time.OffsetDateTime;

/** Карточка единицы техники. */
@Entity
@Table(name = "vehicles")
@Getter
@Setter
@NoArgsConstructor
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "plate_number", nullable = false, unique = true, length = 20)
    private String plateNumber;

    @Column(nullable = false, length = 60)
    private String brand;

    @Column(nullable = false, length = 60)
    private String model;

    @Column(unique = true, length = 17)
    private String vin;

    @Column(name = "manufacture_year")
    private Integer manufactureYear;

    @Column(name = "commissioning_date")
    private LocalDate commissioningDate;

    @Column(name = "current_mileage", nullable = false)
    private int currentMileage;

    @Column(name = "last_service_date")
    private LocalDate lastServiceDate;

    @Column(name = "last_service_mileage", nullable = false)
    private int lastServiceMileage;

    /** Интервал ТО по пробегу, км (может быть не задан, если ТО только по времени). */
    @Column(name = "service_interval_km")
    private Integer serviceIntervalKm;

    /** Интервал ТО по времени, дней (может быть не задан, если ТО только по пробегу). */
    @Column(name = "service_interval_days")
    private Integer serviceIntervalDays;

    @Enumerated(EnumType.STRING)
    @Column(name = "load_level", nullable = false, length = 20)
    private LoadLevel loadLevel = LoadLevel.NORMAL;

    /** Кэшированное состояние ТО для быстрых выборок и фильтрации списка. */
    @Enumerated(EnumType.STRING)
    @Column(name = "service_state", nullable = false, length = 20)
    private ServiceState serviceState = ServiceState.OK;

    @Version
    private Long version;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    public String displayName() {
        return plateNumber + " (" + brand + " " + model + ")";
    }
}
