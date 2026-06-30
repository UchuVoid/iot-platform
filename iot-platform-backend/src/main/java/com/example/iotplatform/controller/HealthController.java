package com.example.iotplatform.controller;

import com.example.iotplatform.common.ApiResponse;
import com.example.iotplatform.mqtt.config.MqttBrokerLifecycle;
import com.example.iotplatform.mqtt.config.MqttProperties;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class HealthController {

    private final MqttProperties mqttProperties;
    private final MqttBrokerLifecycle mqttBrokerLifecycle;

    public HealthController(MqttProperties mqttProperties, MqttBrokerLifecycle mqttBrokerLifecycle) {
        this.mqttProperties = mqttProperties;
        this.mqttBrokerLifecycle = mqttBrokerLifecycle;
    }

    @GetMapping("/health")
    public ApiResponse<Map<String, String>> health() {
        Map<String, String> body = new LinkedHashMap<>();
        body.put("status", "UP");
        body.put("service", "iot-platform");
        body.put("mqtt", resolveMqttStatus());
        return ApiResponse.success(body);
    }

    private String resolveMqttStatus() {
        if (!mqttProperties.isEnabled()) {
            return "DISABLED";
        }
        return mqttBrokerLifecycle.isRunning() ? "UP" : "DOWN";
    }
}
