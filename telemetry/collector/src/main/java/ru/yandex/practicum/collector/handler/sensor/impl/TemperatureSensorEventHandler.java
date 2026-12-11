package ru.yandex.practicum.collector.handler.sensor.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.collector.handler.sensor.SensorEventHandler;
import ru.yandex.practicum.collector.kafka.KafkaProducerService;
import ru.yandex.practicum.collector.mapper.GrpcSensorEventMapper;
import ru.yandex.practicum.grpc.telemetry.event.SensorEventProto;
import ru.yandex.practicum.kafka.telemetry.event.SensorEventAvro;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class TemperatureSensorEventHandler implements SensorEventHandler {
    private final KafkaProducerService kafkaProducer;
    private final GrpcSensorEventMapper sensorEventMapper;
    @Value("${kafka.sensor-topic}")
    private String topic;

    @Override
    public SensorEventProto.PayloadCase getMessageType() {
        return SensorEventProto.PayloadCase.TEMPERATURE_SENSOR;
    }

    @Override
    public void handle(SensorEventProto event) {
        SensorEventAvro sensorEventAvro = sensorEventMapper.toAvro(event);
        Instant timestamp = Instant.ofEpochSecond(event.getTimestamp().getSeconds(), event.getTimestamp().getNanos());
        kafkaProducer.send(sensorEventAvro, sensorEventAvro.getHubId(), timestamp, topic);
    }
}
