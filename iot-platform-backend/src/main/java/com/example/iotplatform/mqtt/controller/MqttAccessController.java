package com.example.iotplatform.mqtt.controller;

import com.example.iotplatform.common.ApiResponse;
import com.example.iotplatform.command.dto.CommandLogResponse;
import com.example.iotplatform.mqtt.dto.MqttAccessResponse;
import com.example.iotplatform.mqtt.dto.MqttSimulatePayloadRequest;
import com.example.iotplatform.mqtt.service.MqttAccessService;
import com.example.iotplatform.telemetry.dto.TelemetryLatestResponse;
import jakarta.validation.Valid;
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

    @PostMapping("/simulate/{deviceId}/online")
    public ApiResponse<Void> simulateOnline(@PathVariable String deviceId) {
        mqttAccessService.simulateOnline(deviceId);
        return ApiResponse.success();
    }

    @PostMapping("/simulate/{deviceId}/offline")
    public ApiResponse<Void> simulateOffline(@PathVariable String deviceId) {
        mqttAccessService.simulateOffline(deviceId);
        return ApiResponse.success();
    }

    @PostMapping("/simulate/{deviceId}/telemetry")
    public ApiResponse<TelemetryLatestResponse> simulateTelemetry(
            @PathVariable String deviceId,
            @Valid @RequestBody MqttSimulatePayloadRequest request) {
        return ApiResponse.success(mqttAccessService.simulateTelemetry(deviceId, request.getPayload()));
    }

    @PostMapping("/simulate/{deviceId}/event")
    public ApiResponse<Void> simulateEvent(
            @PathVariable String deviceId,
            @Valid @RequestBody MqttSimulatePayloadRequest request) {
        mqttAccessService.simulateEvent(deviceId, request.getPayload());
        return ApiResponse.success();
    }

    @PostMapping("/simulate/{deviceId}/command-response")
    public ApiResponse<CommandLogResponse> simulateCommandResponse(
            @PathVariable String deviceId,
            @Valid @RequestBody MqttSimulatePayloadRequest request) {
        return ApiResponse.success(mqttAccessService.simulateCommandResponse(deviceId, request.getPayload()));
    }
}
