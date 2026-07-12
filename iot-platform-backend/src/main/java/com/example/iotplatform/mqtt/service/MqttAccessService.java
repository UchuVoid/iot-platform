package com.example.iotplatform.mqtt.service;

import com.example.iotplatform.device.dto.DeviceDetailResponse;
import com.example.iotplatform.device.service.DeviceService;
import com.example.iotplatform.command.dto.CommandLogResponse;
import com.example.iotplatform.command.service.CommandService;
import com.example.iotplatform.event.service.DeviceEventService;
import com.example.iotplatform.mqtt.config.MqttProperties;
import com.example.iotplatform.mqtt.dto.MqttAccessResponse;
import com.example.iotplatform.security.AdminAuthorization;
import com.example.iotplatform.telemetry.dto.TelemetryLatestResponse;
import com.example.iotplatform.telemetry.service.TelemetryService;
import org.springframework.stereotype.Service;

@Service
public class MqttAccessService {

    private final DeviceService deviceService;
    private final MqttProperties mqttProperties;
    private final MqttDeviceSessionService sessionService;
    private final TelemetryService telemetryService;
    private final DeviceEventService deviceEventService;
    private final CommandService commandService;

    public MqttAccessService(DeviceService deviceService,
                             MqttProperties mqttProperties,
                             MqttDeviceSessionService sessionService,
                             TelemetryService telemetryService,
                             DeviceEventService deviceEventService,
                             CommandService commandService) {
        this.deviceService = deviceService;
        this.mqttProperties = mqttProperties;
        this.sessionService = sessionService;
        this.telemetryService = telemetryService;
        this.deviceEventService = deviceEventService;
        this.commandService = commandService;
    }

    /**
     * Returns MQTT connection parameters including device secret for debugging and client setup.
     * Requires authenticated API access; do not expose password in public-facing UI.
     */
    public MqttAccessResponse getAccessInfo(String deviceId) {
        AdminAuthorization.requireAdmin();
        DeviceDetailResponse device = deviceService.getDevice(deviceId);
        String productId = device.getProductId();

        return new MqttAccessResponse(
                mqttProperties.getAccessHost(),
                mqttProperties.getPort(),
                "MQTT 3.1.1",
                device.getDeviceId(),
                device.getDeviceId(),
                device.getSecret(),
                "iot/" + productId + "/" + deviceId + "/telemetry",
                "iot/" + productId + "/" + deviceId + "/event",
                "iot/" + productId + "/" + deviceId + "/command/+",
                "iot/" + productId + "/" + deviceId + "/command/response",
                "iot/" + productId + "/" + deviceId + "/shadow/delta",
                "{\"temperature\":31.5,\"humidity\":66}",
                "{\"commandId\":\"CMD_DEMO_001\",\"status\":\"success\",\"result\":{\"message\":\"ok\"}}"
        );
    }

    public void simulateOnline(String deviceId) {
        AdminAuthorization.requireAdmin();
        deviceService.getDevice(deviceId);
        sessionService.markOnline(deviceId);
    }

    public void simulateOffline(String deviceId) {
        AdminAuthorization.requireAdmin();
        deviceService.getDevice(deviceId);
        sessionService.markOffline(deviceId);
    }

    public TelemetryLatestResponse simulateTelemetry(String deviceId, String payload) {
        AdminAuthorization.requireAdmin();
        DeviceDetailResponse device = deviceService.getDevice(deviceId);
        return telemetryService.ingestTelemetry(device.getProductId(), deviceId, payload);
    }

    public void simulateEvent(String deviceId, String payload) {
        AdminAuthorization.requireAdmin();
        DeviceDetailResponse device = deviceService.getDevice(deviceId);
        deviceEventService.ingestEvent(device.getProductId(), deviceId, payload);
    }

    public CommandLogResponse simulateCommandResponse(String deviceId, String payload) {
        AdminAuthorization.requireAdmin();
        DeviceDetailResponse device = deviceService.getDevice(deviceId);
        return commandService.handleCommandResponse(device.getProductId(), deviceId, payload);
    }
}
