package com.example.iotplatform.command.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@ConditionalOnProperty(prefix = "iot.mqtt", name = "enabled", havingValue = "false", matchIfMissing = true)
public class NoOpMqttCommandPublisher implements MqttCommandPublisher {

    @Override
    public void publish(String topic, String payload) {
        log.debug("MQTT disabled, skipping publish to topic={}", topic);
    }
}
