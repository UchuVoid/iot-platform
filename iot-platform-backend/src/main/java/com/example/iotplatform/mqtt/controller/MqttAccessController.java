package com.example.iotplatform.mqtt.controller;

import com.example.iotplatform.common.ApiResponse;
import com.example.iotplatform.mqtt.dto.MqttAccessResponse;
import com.example.iotplatform.mqtt.service.MqttAccessService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/mqtt")
public class MqttAccessController {

    private final MqttAccessService mqttAccessService;

    public MqttAccessController(MqttAccessService mqttAccessService) {
        this.mqttAccessService = mqttAccessService;
    }

    @GetMapping("/access/{deviceId}")
    public ApiResponse<MqttAccessResponse> getAccessInfo(@PathVariable String deviceId) {
        return ApiResponse.success(mqttAccessService.getAccessInfo(deviceId));
    }
}
