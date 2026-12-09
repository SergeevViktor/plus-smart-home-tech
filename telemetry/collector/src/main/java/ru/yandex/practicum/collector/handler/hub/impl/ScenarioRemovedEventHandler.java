package ru.yandex.practicum.collector.handler.hub.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import ru.yandex.practicum.collector.handler.hub.HubEventHandler;
import ru.yandex.practicum.collector.kafka.KafkaProducerService;
import ru.yandex.practicum.collector.mapper.GrpcHubEventMapper;
import ru.yandex.practicum.grpc.telemetry.event.HubEventProto;
import ru.yandex.practicum.kafka.telemetry.event.HubEventAvro;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class ScenarioRemovedEventHandler implements HubEventHandler {
    private final KafkaProducerService kafkaProducer;
    private final GrpcHubEventMapper hubEventMapper;
    @Value(value = "${kafka.hub-topic}")
    private String topic;

    @Override
    public HubEventProto.PayloadCase getMessageType() {
        return HubEventProto.PayloadCase.SCENARIO_REMOVED;
    }

    @Override
    public void handle(HubEventProto event) {
        HubEventAvro hubEventAvro = hubEventMapper.toAvro(event);
        Instant timestamp = Instant.ofEpochSecond(event.getTimestamp().getSeconds(), event.getTimestamp().getNanos());
        kafkaProducer.send(hubEventAvro, hubEventAvro.getHubId(), timestamp, topic);
    }
}
