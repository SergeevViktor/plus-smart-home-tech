package ru.yandex.practicum.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.kafka.telemetry.event.ClimateSensorAvro;
import ru.yandex.practicum.kafka.telemetry.event.LightSensorAvro;
import ru.yandex.practicum.kafka.telemetry.event.MotionSensorAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorEventAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorStateAvro;
import ru.yandex.practicum.kafka.telemetry.event.SensorsSnapshotAvro;
import ru.yandex.practicum.kafka.telemetry.event.SwitchSensorAvro;
import ru.yandex.practicum.kafka.telemetry.event.TemperatureSensorAvro;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
public class SensorSnapshotService {
    private final Map<String, SensorsSnapshotAvro> sensorsSnapshotMap = new HashMap<>();

    public Optional<SensorsSnapshotAvro> updateState(SensorEventAvro event) {
        String hubId = event.getHubId();
        String sensorId = event.getId();
        Instant timestamp = event.getTimestamp();

        SensorsSnapshotAvro snapshot = sensorsSnapshotMap.computeIfAbsent(hubId, k ->
                new SensorsSnapshotAvro(hubId, timestamp, new HashMap<>()));
        Map<String, SensorStateAvro> sensorsState = snapshot.getSensorsState();
        SensorStateAvro oldState = sensorsState.get(sensorId);

        if (oldState != null) {
            Instant oldTimestamp = oldState.getTimestamp();

            if (oldTimestamp.isAfter(timestamp)) {
                log.warn("Пропущено событие от датчика с id: {}, old timestamp: {} > new timestamp: {}",
                        sensorId, oldTimestamp, timestamp);
                return Optional.empty();
            }

            if (isUnchanged(oldState.getData(), event.getPayload())) {
                log.info("Состояние датчика {} не изменилось", sensorId);
                return Optional.empty();
            }

            log.debug("Состояние датчика {} изменилось", sensorId);
        } else {
            log.debug("Добавлено состояние для датчика {}", sensorId);
        }

        SensorStateAvro newState = new SensorStateAvro(timestamp, event.getPayload());
        sensorsState.put(sensorId, newState);
        snapshot.setTimestamp(timestamp);

        log.info("Обновлено состояние для датчика {}", sensorId);
        return Optional.of(snapshot);
    }

    private Boolean isUnchanged(Object oldPayload, Object newPayload) {
        if (!oldPayload.getClass().equals(newPayload.getClass())) {
            log.warn("Несоответствие типа payload: {} != {}", oldPayload.getClass(), newPayload.getClass());
            return false;
        }

        switch (oldPayload) {
            case ClimateSensorAvro oldClimate when newPayload instanceof ClimateSensorAvro newClimate -> {
                log.info("Проверка состояния датчика климата");
                return oldClimate.getTemperatureC() == newClimate.getTemperatureC()
                        && oldClimate.getHumidity() == newClimate.getHumidity()
                        && oldClimate.getCo2Level() == newClimate.getCo2Level();
            }
            case LightSensorAvro oldLight when newPayload instanceof LightSensorAvro newLight -> {
                log.info("Проверка состояния датчика света");
                return oldLight.getLinkQuality() == newLight.getLinkQuality()
                        && oldLight.getLuminosity() == newLight.getLuminosity();
            }
            case MotionSensorAvro oldMotion when newPayload instanceof MotionSensorAvro newMotion -> {
                log.info("Проверка состояния датчика движения");
                return oldMotion.getLinkQuality() == newMotion.getLinkQuality()
                        && oldMotion.getMotion() == newMotion.getMotion()
                        && oldMotion.getVoltage() == newMotion.getVoltage();
            }
            case SwitchSensorAvro oldSwitch when newPayload instanceof SwitchSensorAvro newSwitch -> {
                log.info("Проверка состояния датчика-переключателя");
                return oldSwitch.getState() == newSwitch.getState();
            }
            case TemperatureSensorAvro oldTemp when newPayload instanceof TemperatureSensorAvro neTemp -> {
                log.info("Проверка состояния датчика температуры");
                return oldTemp.getTemperatureC() == neTemp.getTemperatureC()
                        && oldTemp.getTemperatureF() == neTemp.getTemperatureF();
            }
            default -> {
                log.warn("Неизмевстный тип payload: {}", oldPayload.getClass());
                return false;
            }
        }
    }
}