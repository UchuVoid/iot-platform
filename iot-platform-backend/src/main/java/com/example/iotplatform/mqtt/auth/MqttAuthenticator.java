package com.example.iotplatform.mqtt.auth;

import com.example.iotplatform.mqtt.service.MqttDeviceSessionService;
import io.moquette.broker.security.IAuthenticator;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
@ConditionalOnProperty(prefix = "iot.mqtt", name = "enabled", havingValue = "true")
public class MqttAuthenticator implements IAuthenticator {

    private final MqttDeviceSessionService sessionService;

    public MqttAuthenticator(MqttDeviceSessionService sessionService) {
        this.sessionService = sessionService;
    }

    @Override
    public boolean checkValid(String clientId, String username, byte[] password) {
        if (clientId == null || username == null || password == null) {
            if (username != null) {
                sessionService.recordAuthFailed(username, clientId, "missing mqtt credentials");
            }
            return false;
        }

        if (!clientId.equals(username)) {
            sessionService.recordAuthFailed(username, clientId, "clientId must equal username");
            return false;
        }

        String secret = new String(password, StandardCharsets.UTF_8);
        boolean valid = sessionService.validateCredentials(username, secret);
        if (!valid) {
            sessionService.recordAuthFailed(username, clientId, "invalid device secret");
        }
        return valid;
    }
}
