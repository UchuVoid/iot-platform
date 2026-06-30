package com.example.iotplatform.mqtt.service;

import com.example.iotplatform.mqtt.dto.MqttTopicMatch;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class MqttTopicRouter {

    public Optional<MqttTopicMatch> match(String topic) {
        if (topic == null || topic.isBlank()) {
            return Optional.empty();
        }

        String[] parts = topic.split("/");
        if (parts.length < 4 || !"iot".equals(parts[0])) {
            return Optional.empty();
        }

        String productId = parts[1];
        String deviceId = parts[2];
        String suffix = parts[3];

        if ("telemetry".equals(suffix) && parts.length == 4) {
            return Optional.of(new MqttTopicMatch(MqttTopicMatch.Type.TELEMETRY, productId, deviceId));
        }
        if ("event".equals(suffix) && parts.length == 4) {
            return Optional.of(new MqttTopicMatch(MqttTopicMatch.Type.EVENT, productId, deviceId));
        }
        if ("command".equals(suffix) && parts.length == 5 && "response".equals(parts[4])) {
            return Optional.of(new MqttTopicMatch(MqttTopicMatch.Type.COMMAND_RESPONSE, productId, deviceId));
        }

        return Optional.empty();
    }
}
