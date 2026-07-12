package com.example.iotplatform.device.service;

import com.example.iotplatform.common.BusinessException;
import com.example.iotplatform.common.ErrorCode;
import com.example.iotplatform.device.dto.DeviceShadowResponse;
import com.example.iotplatform.device.entity.Device;
import com.example.iotplatform.device.entity.DeviceShadow;
import com.example.iotplatform.device.entity.DeviceShadowLog;
import com.example.iotplatform.device.mapper.DeviceMapper;
import com.example.iotplatform.device.mapper.DeviceShadowLogMapper;
import com.example.iotplatform.device.mapper.DeviceShadowMapper;
import com.example.iotplatform.device.support.DeviceShadowDefaults;
import com.example.iotplatform.realtime.service.RealtimeMessageService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeviceShadowServiceTest {

    private static final String INITIAL_SHADOW = """
            {"state":{"reported":{"switch":false,"brightness":40},"desired":{"switch":true,"brightness":80},"delta":{"switch":true,"brightness":80}}}
            """;

    @Mock
    private DeviceMapper deviceMapper;

    @Mock
    private DeviceShadowMapper deviceShadowMapper;

    @Mock
    private DeviceShadowLogMapper deviceShadowLogMapper;

    @Mock
    private RealtimeMessageService realtimeMessageService;

    private DeviceShadowService deviceShadowService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        deviceShadowService = new DeviceShadowService(
                deviceMapper,
                deviceShadowMapper,
                deviceShadowLogMapper,
                realtimeMessageService,
                objectMapper
        );
    }

    @Test
    void getShadowThrowsNotFoundWhenDeviceMissing() {
        when(deviceMapper.selectById("missing")).thenReturn(null);

        assertThatThrownBy(() -> deviceShadowService.getShadow("missing"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                    assertThat(businessException.getMessage()).isEqualTo("device not found");
                });
    }

    @Test
    void getShadowThrowsNotFoundWhenShadowMissing() {
        Device device = new Device();
        device.setDeviceId("DVC_TEST001");

        when(deviceMapper.selectById("DVC_TEST001")).thenReturn(device);
        when(deviceShadowMapper.selectById("DVC_TEST001")).thenReturn(null);

        assertThatThrownBy(() -> deviceShadowService.getShadow("DVC_TEST001"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getMessage()).isEqualTo("device shadow not found");
                });
    }

    @Test
    void getShadowReturnsShadowDataAndVersion() {
        Device device = new Device();
        device.setDeviceId("DVC_TEST001");

        DeviceShadow shadow = new DeviceShadow();
        shadow.setDeviceId("DVC_TEST001");
        shadow.setShadowData(DeviceShadowDefaults.INITIAL_SHADOW_DATA);
        shadow.setVersion(DeviceShadowDefaults.INITIAL_VERSION);
        shadow.setUpdatedTime(LocalDateTime.now());

        when(deviceMapper.selectById("DVC_TEST001")).thenReturn(device);
        when(deviceShadowMapper.selectById("DVC_TEST001")).thenReturn(shadow);

        DeviceShadowResponse response = deviceShadowService.getShadow("DVC_TEST001");

        assertThat(response.getDeviceId()).isEqualTo("DVC_TEST001");
        assertThat(response.getVersion()).isEqualTo(1);
    }

    @Test
    void mergeReportedUpdatesReportedRecalculatesDeltaAndIncrementsVersion() {
        Device device = new Device();
        device.setDeviceId("DVC_LIGHT_001");

        DeviceShadow shadow = new DeviceShadow();
        shadow.setDeviceId("DVC_LIGHT_001");
        shadow.setShadowData(INITIAL_SHADOW);
        shadow.setVersion(3);
        shadow.setUpdatedTime(LocalDateTime.now());

        when(deviceMapper.selectById("DVC_LIGHT_001")).thenReturn(device);
        when(deviceShadowMapper.selectById("DVC_LIGHT_001")).thenReturn(shadow);
        when(deviceShadowMapper.updateById(any(DeviceShadow.class))).thenReturn(1);
        when(deviceShadowLogMapper.insert(any(DeviceShadowLog.class))).thenReturn(1);

        DeviceShadowResponse response = deviceShadowService.mergeReported("DVC_LIGHT_001",
                Map.of("switch", true, "brightness", 80));

        assertThat(response.getVersion()).isEqualTo(4);
        assertThat(response.getShadowData()).contains("\"delta\":{}");

        ArgumentCaptor<DeviceShadowLog> logCaptor = ArgumentCaptor.forClass(DeviceShadowLog.class);
        verify(deviceShadowLogMapper).insert(logCaptor.capture());
        assertThat(logCaptor.getValue().getChangeType()).isEqualTo("reported");
    }

    @Test
    void updateDesiredStoresDesiredRecalculatesDeltaAndIncrementsVersion() {
        Device device = new Device();
        device.setDeviceId("DVC_LIGHT_001");

        DeviceShadow shadow = new DeviceShadow();
        shadow.setDeviceId("DVC_LIGHT_001");
        shadow.setShadowData(DeviceShadowDefaults.INITIAL_SHADOW_DATA);
        shadow.setVersion(1);
        shadow.setUpdatedTime(LocalDateTime.now());

        when(deviceMapper.selectById("DVC_LIGHT_001")).thenReturn(device);
        when(deviceShadowMapper.selectById("DVC_LIGHT_001")).thenReturn(shadow);
        when(deviceShadowMapper.updateById(any(DeviceShadow.class))).thenReturn(1);
        when(deviceShadowLogMapper.insert(any(DeviceShadowLog.class))).thenReturn(1);

        DeviceShadowResponse response = deviceShadowService.updateDesired("DVC_LIGHT_001",
                "{\"switch\":true,\"brightness\":80}");

        assertThat(response.getVersion()).isEqualTo(2);
        assertThat(response.getShadowData()).contains("\"desired\"");

        ArgumentCaptor<DeviceShadowLog> logCaptor = ArgumentCaptor.forClass(DeviceShadowLog.class);
        verify(deviceShadowLogMapper).insert(logCaptor.capture());
        assertThat(logCaptor.getValue().getChangeType()).isEqualTo("desired");
    }

    @Test
    void updateDesiredDoesNotPutNumericallyEqualValuesIntoDelta() {
        Device device = new Device();
        device.setDeviceId("DVC_TEMP_001");

        DeviceShadow shadow = new DeviceShadow();
        shadow.setDeviceId("DVC_TEMP_001");
        shadow.setShadowData("""
                {"state":{"reported":{"humidity":70,"temperature":15},"desired":{},"delta":{}}}
                """);
        shadow.setVersion(7);
        shadow.setUpdatedTime(LocalDateTime.now());

        when(deviceMapper.selectById("DVC_TEMP_001")).thenReturn(device);
        when(deviceShadowMapper.selectById("DVC_TEMP_001")).thenReturn(shadow);
        when(deviceShadowMapper.updateById(any(DeviceShadow.class))).thenReturn(1);
        when(deviceShadowLogMapper.insert(any(DeviceShadowLog.class))).thenReturn(1);

        DeviceShadowResponse response = deviceShadowService.updateDesired("DVC_TEMP_001",
                "{\"humidity\":29,\"temperature\":15.0}");

        Map<String, Object> root = readJsonMap(response.getShadowData());
        Map<String, Object> state = asStringObjectMap(root.get("state"));
        Map<String, Object> delta = asStringObjectMap(state.get("delta"));
        assertThat(delta).containsEntry("humidity", 29);
        assertThat(delta).doesNotContainKey("temperature");
    }

    private Map<String, Object> readJsonMap(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception ex) {
            throw new AssertionError("Expected valid JSON", ex);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asStringObjectMap(Object value) {
        return (Map<String, Object>) value;
    }

    @Test
    void updateDesiredRejectsInvalidJson() {
        Device device = new Device();
        device.setDeviceId("DVC_LIGHT_001");

        DeviceShadow shadow = new DeviceShadow();
        shadow.setDeviceId("DVC_LIGHT_001");
        shadow.setShadowData(DeviceShadowDefaults.INITIAL_SHADOW_DATA);
        shadow.setVersion(1);

        when(deviceMapper.selectById("DVC_LIGHT_001")).thenReturn(device);
        when(deviceShadowMapper.selectById("DVC_LIGHT_001")).thenReturn(shadow);

        assertThatThrownBy(() -> deviceShadowService.updateDesired("DVC_LIGHT_001", "not-json"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getMessage()).isEqualTo("desired must be valid json object");
                });
    }
}
