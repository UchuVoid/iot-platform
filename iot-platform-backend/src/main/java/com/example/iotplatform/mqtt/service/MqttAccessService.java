package com.example.iotplatform.mqtt.service;

import com.example.iotplatform.device.dto.DeviceDetailResponse;
import com.example.iotplatform.device.service.DeviceService;
import com.example.iotplatform.mqtt.config.MqttProperties;
import com.example.iotplatform.mqtt.dto.MqttAccessResponse;
import com.example.iotplatform.security.AdminAuthorization;
import org.springframework.stereotype.Service;

@Service
public class MqttAccessService {

    private final DeviceService deviceService;
    private final MqttProperties mqttProperties;

    public MqttAccessService(DeviceService deviceService, MqttProperties mqttProperties) {
        this.deviceService = deviceService;
        this.mqttProperties = mqttProperties;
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
}
