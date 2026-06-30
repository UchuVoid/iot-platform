package com.example.iotplatform.mqtt.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class MqttTopicMatch {

    public enum Type {
        TELEMETRY,
        EVENT,
        COMMAND_RESPONSE
    }

    private Type type;
    private String productId;
    private String deviceId;
}
