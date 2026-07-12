package com.example.iotplatform.mqtt.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class MqttSimulatePayloadRequest {

    @NotBlank(message = "payload must not be blank")
    private String payload;
}
