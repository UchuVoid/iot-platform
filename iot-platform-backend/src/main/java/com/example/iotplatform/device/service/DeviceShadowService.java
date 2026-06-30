package com.example.iotplatform.device.service;

import com.example.iotplatform.common.BusinessException;
import com.example.iotplatform.common.ErrorCode;
import com.example.iotplatform.device.dto.DeviceShadowResponse;
import com.example.iotplatform.device.entity.Device;
import com.example.iotplatform.device.entity.DeviceShadow;
import com.example.iotplatform.device.mapper.DeviceMapper;
import com.example.iotplatform.device.mapper.DeviceShadowMapper;
import org.springframework.stereotype.Service;

@Service
public class DeviceShadowService {

    private final DeviceMapper deviceMapper;
    private final DeviceShadowMapper deviceShadowMapper;

    public DeviceShadowService(DeviceMapper deviceMapper, DeviceShadowMapper deviceShadowMapper) {
        this.deviceMapper = deviceMapper;
        this.deviceShadowMapper = deviceShadowMapper;
    }

    public DeviceShadowResponse getShadow(String deviceId) {
        Device device = deviceMapper.selectById(deviceId);
        if (device == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "device not found");
        }

        DeviceShadow shadow = deviceShadowMapper.selectById(deviceId);
        if (shadow == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "device shadow not found");
        }

        return new DeviceShadowResponse(
                shadow.getDeviceId(),
                shadow.getShadowData(),
                shadow.getVersion(),
                shadow.getUpdatedTime()
        );
    }
}
