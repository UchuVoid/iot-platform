package com.example.iotplatform.mqtt.service;

import com.example.iotplatform.device.entity.Device;
import com.example.iotplatform.device.mapper.DeviceMapper;
import com.example.iotplatform.log.entity.DeviceConnectLog;
import com.example.iotplatform.log.mapper.DeviceConnectLogMapper;
import com.example.iotplatform.realtime.service.RealtimeMessageService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MqttDeviceSessionServiceTest {

    private static final String DEVICE_ID = "DVC_TEMP_001";
    private static final String SECRET = "temp-secret-001";

    @Mock
    private DeviceMapper deviceMapper;

    @Mock
    private DeviceConnectLogMapper connectLogMapper;

    @Mock
    private RealtimeMessageService realtimeMessageService;

    @InjectMocks
    private MqttDeviceSessionService sessionService;

    @Test
    void validateCredentialsReturnsTrueForCorrectSecret() {
        when(deviceMapper.selectById(DEVICE_ID)).thenReturn(buildDevice());

        assertThat(sessionService.validateCredentials(DEVICE_ID, SECRET)).isTrue();
    }

    @Test
    void validateCredentialsReturnsFalseForWrongSecret() {
        when(deviceMapper.selectById(DEVICE_ID)).thenReturn(buildDevice());

        assertThat(sessionService.validateCredentials(DEVICE_ID, "wrong")).isFalse();
    }

    @Test
    void markOnlineUpdatesDeviceStatusAndLogs() {
        Device device = buildDevice();
        device.setActivatedTime(null);

        when(deviceMapper.selectById(DEVICE_ID)).thenReturn(device);
        when(deviceMapper.updateById(any(Device.class))).thenReturn(1);
        when(connectLogMapper.insert(any(DeviceConnectLog.class))).thenReturn(1);

        sessionService.markOnline(DEVICE_ID);

        assertThat(device.getStatus()).isEqualTo("online");
        assertThat(device.getLastOnlineTime()).isNotNull();
        assertThat(device.getActivatedTime()).isNotNull();

        ArgumentCaptor<DeviceConnectLog> captor = ArgumentCaptor.forClass(DeviceConnectLog.class);
        verify(connectLogMapper).insert(captor.capture());
        assertThat(captor.getValue().getEventType()).isEqualTo("online");
    }

    @Test
    void markOnlineDoesNotOverwriteActivatedTime() {
        Device device = buildDevice();
        LocalDateTime activated = LocalDateTime.now().minusDays(1);
        device.setActivatedTime(activated);

        when(deviceMapper.selectById(DEVICE_ID)).thenReturn(device);
        when(deviceMapper.updateById(any(Device.class))).thenReturn(1);
        when(connectLogMapper.insert(any(DeviceConnectLog.class))).thenReturn(1);

        sessionService.markOnline(DEVICE_ID);

        assertThat(device.getActivatedTime()).isEqualTo(activated);
    }

    @Test
    void markOfflineUpdatesDeviceStatusAndLogs() {
        Device device = buildDevice();
        device.setStatus("online");

        when(deviceMapper.selectById(DEVICE_ID)).thenReturn(device);
        when(deviceMapper.updateById(any(Device.class))).thenReturn(1);
        when(connectLogMapper.insert(any(DeviceConnectLog.class))).thenReturn(1);

        sessionService.markOffline(DEVICE_ID);

        assertThat(device.getStatus()).isEqualTo("offline");

        ArgumentCaptor<DeviceConnectLog> captor = ArgumentCaptor.forClass(DeviceConnectLog.class);
        verify(connectLogMapper).insert(captor.capture());
        assertThat(captor.getValue().getEventType()).isEqualTo("offline");
    }

    @Test
    void recordAuthFailedWritesLog() {
        when(deviceMapper.selectById(DEVICE_ID)).thenReturn(buildDevice());
        when(connectLogMapper.insert(any(DeviceConnectLog.class))).thenReturn(1);

        sessionService.recordAuthFailed(DEVICE_ID, DEVICE_ID, "invalid device secret");

        ArgumentCaptor<DeviceConnectLog> captor = ArgumentCaptor.forClass(DeviceConnectLog.class);
        verify(connectLogMapper).insert(captor.capture());
        assertThat(captor.getValue().getEventType()).isEqualTo("auth_failed");
        assertThat(captor.getValue().getReason()).isEqualTo("invalid device secret");
    }

    @Test
    void recordAuthFailedSkipsWhenDeviceNotFound() {
        when(deviceMapper.selectById("UNKNOWN")).thenReturn(null);

        sessionService.recordAuthFailed("UNKNOWN", "UNKNOWN", "invalid device secret");

        verify(connectLogMapper, never()).insert(any(DeviceConnectLog.class));
    }

    @Test
    void recordAuthFailedSkipsWhenDeviceIdNull() {
        sessionService.recordAuthFailed(null, null, "invalid device secret");

        verify(connectLogMapper, never()).insert(any(DeviceConnectLog.class));
    }

    @Test
    void markOnlineDoesNotThrowWhenDatabaseFails() {
        when(deviceMapper.selectById(DEVICE_ID)).thenThrow(new RuntimeException("db down"));

        assertThatCode(() -> sessionService.markOnline(DEVICE_ID)).doesNotThrowAnyException();
    }

    @Test
    void recordAuthFailedDoesNotThrowWhenInsertFails() {
        when(deviceMapper.selectById(DEVICE_ID)).thenReturn(buildDevice());
        doThrow(new RuntimeException("db down")).when(connectLogMapper).insert(any(DeviceConnectLog.class));

        assertThatCode(() -> sessionService.recordAuthFailed(DEVICE_ID, DEVICE_ID, "invalid device secret"))
                .doesNotThrowAnyException();
    }

    @Test
    void validateCredentialsReturnsFalseWhenSecretIsNull() {
        Device device = buildDevice();
        device.setSecret(null);
        when(deviceMapper.selectById(DEVICE_ID)).thenReturn(device);

        assertThat(sessionService.validateCredentials(DEVICE_ID, SECRET)).isFalse();
    }

    private Device buildDevice() {
        Device device = new Device();
        device.setDeviceId(DEVICE_ID);
        device.setSecret(SECRET);
        device.setStatus("offline");
        return device;
    }
}
