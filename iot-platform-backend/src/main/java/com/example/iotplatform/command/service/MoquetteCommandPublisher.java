package com.example.iotplatform.command.service;

import com.example.iotplatform.mqtt.config.MoquetteServerHolder;
import io.moquette.broker.Server;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.mqtt.MqttMessageBuilders;
import io.netty.handler.codec.mqtt.MqttQoS;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

@Slf4j
@Service
@ConditionalOnProperty(prefix = "iot.mqtt", name = "enabled", havingValue = "true")
public class MoquetteCommandPublisher implements MqttCommandPublisher {

    private static final String INTERNAL_CLIENT_ID = "iot-platform-command-publisher";

    private final MoquetteServerHolder serverHolder;

    public MoquetteCommandPublisher(MoquetteServerHolder serverHolder) {
        this.serverHolder = serverHolder;
    }

    @Override
    public void publish(String topic, String payload) {
        Server server = serverHolder.getServer();
        var message = MqttMessageBuilders.publish()
                .topicName(topic)
                .qos(MqttQoS.AT_LEAST_ONCE)
                .payload(Unpooled.copiedBuffer(payload, StandardCharsets.UTF_8))
                .build();
        server.internalPublish(message, INTERNAL_CLIENT_ID);
        log.debug("Published MQTT command to topic={}", topic);
    }
}
