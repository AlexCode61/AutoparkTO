package ru.avtopark.to.vehicle;

import ru.avtopark.to.maintenance.ServiceState;

/**
 * Публикуется после любого изменения карточки, влияющего на сроки ТО
 * (создание, редактирование, ввод пробега, выполнение ТО, ежедневный пересчёт).
 *
 * @param vehicleId     идентификатор техники
 * @param previousState состояние ТО до изменения (null для новой техники)
 * @param currentState  состояние ТО после изменения
 * @param cause         причина изменения (для логов и live-обновлений)
 */
public record VehicleChangedEvent(Long vehicleId, ServiceState previousState, ServiceState currentState,
                                  String cause) {

    public boolean stateChanged() {
        return previousState != currentState;
    }
}
