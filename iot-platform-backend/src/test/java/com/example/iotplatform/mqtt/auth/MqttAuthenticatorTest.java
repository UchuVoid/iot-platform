package com.example.iotplatform.mqtt.auth;

import com.example.iotplatform.device.entity.Device;
import com.example.iotplatform.device.mapper.DeviceMapper;
import com.example.iotplatform.log.entity.DeviceConnectLog;
import com.example.iotplatform.log.mapper.DeviceConnectLogMapper;
import com.example.iotplatform.mqtt.service.MqttDeviceSessionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MqttAuthenticatorTest {

    private static final String DEVICE_ID = "DVC_TEMP_001";
    private static final String SECRET = "temp-secret-001";

    @Mock
    private DeviceMapper deviceMapper;

    @Mock
    private DeviceConnectLogMapper connectLogMapper;

    @InjectMocks
    private MqttDeviceSessionService sessionService;

    private MqttAuthenticator authenticator;

    @BeforeEach
    void setUp() {
        authenticator = new MqttAuthenticator(sessionService);
    }

    @Test
    void rejectsNullClientId() {
        assertThat(authenticator.checkValid(null, DEVICE_ID, SECRET.getBytes(StandardCharsets.UTF_8))).isFalse();
        verify(connectLogMapper, never()).insert(any(DeviceConnectLog.class));
    }

    @Test
    void rejectsNullUsername() {
        assertThat(authenticator.checkValid(DEVICE_ID, null, SECRET.getBytes(StandardCharsets.UTF_8))).isFalse();
        verify(connectLogMapper, never()).insert(any(DeviceConnectLog.class));
    }

    @Test
    void rejectsNullPassword() {
        when(deviceMapper.selectById(DEVICE_ID)).thenReturn(buildDevice());

        assertThat(authenticator.checkValid(DEVICE_ID, DEVICE_ID, null)).isFalse();

        ArgumentCaptor<DeviceConnectLog> captor = ArgumentCaptor.forClass(DeviceConnectLog.class);
        verify(connectLogMapper).insert(captor.capture());
        assertThat(captor.getValue().getEventType()).isEqualTo("auth_failed");
        assertThat(captor.getValue().getReason()).isEqualTo("missing mqtt credentials");
    }

    @Test
    void rejectsWhenClientIdNotEqualUsername() {
        Device otherDevice = buildDevice();
        otherDevice.setDeviceId("OTHER_ID");
        when(deviceMapper.selectById("OTHER_ID")).thenReturn(otherDevice);

        assertThat(authenticator.checkValid(DEVICE_ID, "OTHER_ID", SECRET.getBytes(StandardCharsets.UTF_8))).isFalse();

        ArgumentCaptor<DeviceConnectLog> captor = ArgumentCaptor.forClass(DeviceConnectLog.class);
        verify(connectLogMapper).insert(captor.capture());
        assertThat(captor.getValue().getEventType()).isEqualTo("auth_failed");
        assertThat(captor.getValue().getReason()).isEqualTo("clientId must equal username");
    }

    @Test
    void rejectsWhenDeviceNotFound() {
        when(deviceMapper.selectById(DEVICE_ID)).thenReturn(null);

        assertThat(authenticator.checkValid(DEVICE_ID, DEVICE_ID, SECRET.getBytes(StandardCharsets.UTF_8))).isFalse();
        verify(connectLogMapper, never()).insert(any(DeviceConnectLog.class));
    }

    @Test
    void rejectsWrongSecret() {
        when(deviceMapper.selectById(DEVICE_ID)).thenReturn(buildDevice());

        assertThat(authenticator.checkValid(DEVICE_ID, DEVICE_ID, "wrong".getBytes(StandardCharsets.UTF_8))).isFalse();

        ArgumentCaptor<DeviceConnectLog> captor = ArgumentCaptor.forClass(DeviceConnectLog.class);
        verify(connectLogMapper).insert(captor.capture());
        assertThat(captor.getValue().getEventType()).isEqualTo("auth_failed");
        assertThat(captor.getValue().getReason()).isEqualTo("invalid device secret");
    }

    @Test
    void acceptsValidCredentials() {
        when(deviceMapper.selectById(DEVICE_ID)).thenReturn(buildDevice());

        assertThat(authenticator.checkValid(DEVICE_ID, DEVICE_ID, SECRET.getBytes(StandardCharsets.UTF_8))).isTrue();
        verify(connectLogMapper, never()).insert(any(DeviceConnectLog.class));
    }

    private Device buildDevice() {
        Device device = new Device();
        device.setDeviceId(DEVICE_ID);
        device.setSecret(SECRET);
        return device;
    }
}
