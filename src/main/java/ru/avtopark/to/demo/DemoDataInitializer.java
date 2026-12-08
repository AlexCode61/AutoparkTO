package ru.avtopark.to.demo;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.avtopark.to.user.AppUser;
import ru.avtopark.to.user.AppUserRepository;
import ru.avtopark.to.user.Role;
import ru.avtopark.to.vehicle.LoadLevel;
import ru.avtopark.to.vehicle.MileageLog;
import ru.avtopark.to.vehicle.MileageLogRepository;
import ru.avtopark.to.vehicle.Vehicle;
import ru.avtopark.to.vehicle.VehicleDtos;
import ru.avtopark.to.vehicle.VehicleRepository;
import ru.avtopark.to.vehicle.VehicleService;

import java.time.Clock;
import java.time.LocalDate;
import java.time.OffsetDateTime;

/**
 * Демонстрационные данные (профиль demo): диспетчер и несколько единиц техники в разных состояниях ТО,
 * с историей пробега за последние 60 дней для прогноза износа.
 */
@Slf4j
@Component
@Profile("demo")
@Order(2)
@RequiredArgsConstructor
public class DemoDataInitializer implements ApplicationRunner {

    private final VehicleRepository vehicleRepository;
    private final VehicleService vehicleService;
    private final MileageLogRepository mileageLogRepository;
    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!userRepository.existsByUsernameIgnoreCase("dispatcher")) {
            AppUser d = new AppUser();
            d.setUsername("dispatcher");
            d.setPasswordHash(passwordEncoder.encode("dispatcher123"));
            d.setFullName("Диспетчер автопарка");
            d.setRole(Role.DISPATCHER);
            d.setEnabled(true);
            userRepository.save(d);
        }
        if (vehicleRepository.count() > 0) {
            return;
        }
        LocalDate today = LocalDate.now(clock);
        // в норме
        create("А001АА95", "Lada", "Largus", "XTAKS045LN1234567", 2021, today.minusYears(3),
                41_200, today.minusDays(40), 38_000, 15_000, 365, LoadLevel.NORMAL, 60);
        // скоро ТО по пробегу
        create("В777ОР95", "ГАЗ", "Газель Next", "X96A21R32N2876543", 2022, today.minusYears(2),
                87_400, today.minusDays(70), 78_000, 10_000, 365, LoadLevel.HEAVY, 140);
        // скоро ТО по дате
        create("Е555КХ95", "Toyota", "Camry", "XW7BF4FK10S123456", 2020, today.minusYears(4),
                95_300, today.minusDays(170), 90_000, 15_000, 180, LoadLevel.LIGHT, 30);
        // просрочено
        create("К321МН95", "КАМАЗ", "5490", "XTC549005N2512345", 2019, today.minusYears(5),
                312_800, today.minusDays(120), 300_000, 12_000, 180, LoadLevel.SEVERE, 110);
        // только интервал по времени (спецтехника)
        create("Т909ТТ95", "JCB", "3CX", null, 2018, today.minusYears(6),
                5_400, today.minusDays(300), 5_100, null, 365, LoadLevel.HEAVY, 1);
        log.info("Загружены демонстрационные данные: {} ед. техники", vehicleRepository.count());
    }

    private void create(String plate, String brand, String model, String vin, int year, LocalDate commissioning,
                        int mileage, LocalDate lastServiceDate, int lastServiceMileage, Integer intervalKm,
                        Integer intervalDays, LoadLevel load, int dailyKm) {
        int startMileage = Math.max(lastServiceMileage, mileage - dailyKm * 60);
        VehicleDtos.Response created = vehicleService.create(new VehicleDtos.Request(plate, brand, model, vin, year,
                commissioning, mileage, lastServiceDate, lastServiceMileage, intervalKm, intervalDays, load));
        Vehicle vehicle = vehicleService.load(created.id());
        // история пробега: точки раз в 10 дней за последние 60 дней
        OffsetDateTime now = OffsetDateTime.now(clock);
        for (int daysAgo = 60; daysAgo >= 10; daysAgo -= 10) {
            int value = startMileage + (mileage - startMileage) * (60 - daysAgo) / 60;
            MileageLog entry = new MileageLog();
            entry.setVehicle(vehicle);
            entry.setMileage(value);
            entry.setRecordedAt(now.minusDays(daysAgo));
            entry.setRecordedBy("demo");
            entry.setNote("Демо-данные");
            mileageLogRepository.save(entry);
        }
    }
}
