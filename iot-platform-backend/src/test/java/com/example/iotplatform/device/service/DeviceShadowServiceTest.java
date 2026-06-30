package com.example.iotplatform.device.service;

import com.example.iotplatform.common.BusinessException;
import com.example.iotplatform.common.ErrorCode;
import com.example.iotplatform.device.dto.DeviceShadowResponse;
import com.example.iotplatform.device.entity.Device;
import com.example.iotplatform.device.entity.DeviceShadow;
import com.example.iotplatform.device.mapper.DeviceMapper;
import com.example.iotplatform.device.mapper.DeviceShadowMapper;
import com.example.iotplatform.device.support.DeviceShadowDefaults;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeviceShadowServiceTest {

    @Mock
    private DeviceMapper deviceMapper;

    @Mock
    private DeviceShadowMapper deviceShadowMapper;

    @InjectMocks
    private DeviceShadowService deviceShadowService;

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
                    assertThat(businessException.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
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
        assertThat(response.getShadowData()).isEqualTo(DeviceShadowDefaults.INITIAL_SHADOW_DATA);
        assertThat(response.getVersion()).isEqualTo(1);
    }
}
