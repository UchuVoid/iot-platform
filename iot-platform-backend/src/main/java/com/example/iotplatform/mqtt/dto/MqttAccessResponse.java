package com.example.iotplatform.mqtt.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class MqttAccessResponse {

    private String host;

    private Integer port;

    private String protocol;

    private String clientId;

    private String username;

    private String password;

    private String telemetryTopic;

    private String eventTopic;

    private String commandSubscribeTopic;

    private String commandResponseTopic;

    private String shadowDeltaTopic;

    private String telemetryPayloadExample;

    private String commandResponsePayloadExample;
}
