package ru.avtopark.to.export;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.avtopark.to.maintenance.MaintenanceRecord;
import ru.avtopark.to.maintenance.MaintenanceService;
import ru.avtopark.to.maintenance.MaintenanceStatus;
import ru.avtopark.to.maintenance.ServiceDue;
import ru.avtopark.to.maintenance.ServiceState;
import ru.avtopark.to.vehicle.Vehicle;
import ru.avtopark.to.vehicle.VehicleService;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ExportService {

    private final VehicleService vehicleService;
    private final MaintenanceService maintenanceService;

    public record ExportFile(String fileName, String contentType, byte[] content) {
    }

    @Transactional(readOnly = true)
    public ExportFile vehicles(ExportFormat format, ServiceState state) {
        List<String> headers = List.of("ID", "Госномер", "Марка", "Модель", "VIN", "Год выпуска",
                "Начало эксплуатации", "Пробег, км", "Нагрузка", "Последнее ТО (дата)", "Последнее ТО (пробег)",
                "Интервал, км", "Интервал, дней", "Следующее ТО (пробег)", "Следующее ТО (дата)",
                "Осталось, км", "Осталось, дней", "Состояние ТО");
        List<List<Object>> rows = new ArrayList<>();
        for (Vehicle v : vehicleService.findAllForExport(state)) {
            ServiceDue due = vehicleService.due(v);
            rows.add(Arrays.asList(v.getId(), v.getPlateNumber(), v.getBrand(), v.getModel(), v.getVin(),
                    v.getManufactureYear(), v.getCommissioningDate(), v.getCurrentMileage(), v.getLoadLevel().title(),
                    v.getLastServiceDate(), v.getLastServiceMileage(), v.getServiceIntervalKm(),
                    v.getServiceIntervalDays(), due.nextServiceMileage(), due.nextServiceDate(), due.remainingKm(),
                    due.remainingDays(), stateTitle(due.state())));
        }
        return build("vehicles", "Техника", format, headers, rows);
    }

    @Transactional(readOnly = true)
    public ExportFile maintenance(ExportFormat format, Long vehicleId, Collection<MaintenanceStatus> statuses,
                                  LocalDate from, LocalDate to) {
        List<String> headers = List.of("ID", "Госномер", "Техника", "Статус", "Источник", "Плановая дата",
                "Плановый пробег", "Дата выполнения", "Пробег выполнения", "Работы", "Комментарий",
                "Создал", "Выполнил", "Создано");
        List<List<Object>> rows = new ArrayList<>();
        for (MaintenanceRecord r : maintenanceService.findForExport(vehicleId, statuses, from, to)) {
            rows.add(Arrays.asList(r.getId(), r.getVehicle().getPlateNumber(),
                    r.getVehicle().getBrand() + " " + r.getVehicle().getModel(), statusTitle(r.getStatus()),
                    r.getSource().name(), r.getDueDate(), r.getDueMileage(), r.getCompletedDate(),
                    r.getCompletedMileage(), r.getWorkDescription(), r.getComment(), r.getCreatedBy(),
                    r.getCompletedBy(), r.getCreatedAt()));
        }
        return build("maintenance", "ТО", format, headers, rows);
    }

    private static ExportFile build(String baseName, String sheet, ExportFormat format, List<String> headers,
                                    List<List<Object>> rows) {
        TableData table = new TableData(sheet, headers, rows);
        byte[] content = format == ExportFormat.XLSX ? XlsxWriter.write(table) : CsvWriter.write(table);
        String fileName = baseName + "_" + LocalDate.now() + "." + format.extension();
        return new ExportFile(fileName, format.contentType(), content);
    }

    private static String stateTitle(ServiceState s) {
        return switch (s) {
            case OK -> "В норме";
            case UPCOMING -> "Скоро ТО";
            case OVERDUE -> "Срок наступил";
        };
    }

    private static String statusTitle(MaintenanceStatus s) {
        return switch (s) {
            case PLANNED -> "Запланировано";
            case IN_PROGRESS -> "Выполняется";
            case DONE -> "Выполнено";
            case CANCELLED -> "Отменено";
        };
    }
}
