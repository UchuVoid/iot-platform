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
import com.example.iotplatform.realtime.service.RealtimeMessageService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Service
public class DeviceShadowService {

    private final DeviceMapper deviceMapper;
    private final DeviceShadowMapper deviceShadowMapper;
    private final DeviceShadowLogMapper deviceShadowLogMapper;
    private final RealtimeMessageService realtimeMessageService;
    private final ObjectMapper objectMapper;

    public DeviceShadowService(DeviceMapper deviceMapper,
                               DeviceShadowMapper deviceShadowMapper,
                               DeviceShadowLogMapper deviceShadowLogMapper,
                               RealtimeMessageService realtimeMessageService,
                               ObjectMapper objectMapper) {
        this.deviceMapper = deviceMapper;
        this.deviceShadowMapper = deviceShadowMapper;
        this.deviceShadowLogMapper = deviceShadowLogMapper;
        this.realtimeMessageService = realtimeMessageService;
        this.objectMapper = objectMapper;
    }

    public DeviceShadowResponse getShadow(String deviceId) {
        Device device = requireDevice(deviceId);
        DeviceShadow shadow = requireShadow(device.getDeviceId());
        return toResponse(shadow);
    }

    @Transactional
    public DeviceShadowResponse mergeReported(String deviceId, Map<String, Object> reportedPatch) {
        requireDevice(deviceId);
        DeviceShadow shadow = requireShadow(deviceId);

        Map<String, Object> shadowRoot = parseShadowRoot(shadow.getShadowData());
        String beforeState = shadow.getShadowData();

        @SuppressWarnings("unchecked")
        Map<String, Object> state = (Map<String, Object>) shadowRoot.computeIfAbsent("state", k -> new LinkedHashMap<>());
        @SuppressWarnings("unchecked")
        Map<String, Object> reported = (Map<String, Object>) state.computeIfAbsent("reported", k -> new LinkedHashMap<>());
        reported.putAll(reportedPatch);

        @SuppressWarnings("unchecked")
        Map<String, Object> desired = (Map<String, Object>) state.getOrDefault("desired", new LinkedHashMap<>());
        state.put("delta", calculateDelta(reported, desired));

        return persistShadowChange(shadow, shadowRoot, beforeState, "reported");
    }

    @Transactional
    public DeviceShadowResponse updateDesired(String deviceId, String desiredJson) {
        requireDevice(deviceId);
        DeviceShadow shadow = requireShadow(deviceId);

        Map<String, Object> desiredPatch;
        try {
            desiredPatch = objectMapper.readValue(desiredJson, new TypeReference<Map<String, Object>>() {});
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "desired must be valid json object");
        }
        if (desiredPatch == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "desired must be valid json object");
        }

        Map<String, Object> shadowRoot = parseShadowRoot(shadow.getShadowData());
        String beforeState = shadow.getShadowData();

        @SuppressWarnings("unchecked")
        Map<String, Object> state = (Map<String, Object>) shadowRoot.computeIfAbsent("state", k -> new LinkedHashMap<>());
        @SuppressWarnings("unchecked")
        Map<String, Object> desired = (Map<String, Object>) state.computeIfAbsent("desired", k -> new LinkedHashMap<>());
        desired.putAll(desiredPatch);

        @SuppressWarnings("unchecked")
        Map<String, Object> reported = (Map<String, Object>) state.getOrDefault("reported", new LinkedHashMap<>());
        state.put("delta", calculateDelta(reported, desired));

        return persistShadowChange(shadow, shadowRoot, beforeState, "desired");
    }

    public Map<String, Object> getDelta(String deviceId) {
        DeviceShadow shadow = requireShadow(deviceId);
        Map<String, Object> shadowRoot = parseShadowRoot(shadow.getShadowData());
        @SuppressWarnings("unchecked")
        Map<String, Object> state = (Map<String, Object>) shadowRoot.getOrDefault("state", Map.of());
        @SuppressWarnings("unchecked")
        Map<String, Object> delta = (Map<String, Object>) state.getOrDefault("delta", Map.of());
        return delta;
    }

    private DeviceShadowResponse persistShadowChange(DeviceShadow shadow,
                                                     Map<String, Object> shadowRoot,
                                                     String beforeState,
                                                     String changeType) {
        String afterState;
        try {
            afterState = objectMapper.writeValueAsString(shadowRoot);
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "failed to serialize shadow data");
        }

        shadow.setShadowData(afterState);
        shadow.setVersion(shadow.getVersion() + 1);
        shadow.setUpdatedTime(LocalDateTime.now());
        deviceShadowMapper.updateById(shadow);

        DeviceShadowLog logEntry = new DeviceShadowLog();
        logEntry.setDeviceId(shadow.getDeviceId());
        logEntry.setVersion(shadow.getVersion());
        logEntry.setChangeType(changeType);
        logEntry.setBeforeState(beforeState);
        logEntry.setAfterState(afterState);
        logEntry.setCreatedTime(LocalDateTime.now());
        deviceShadowLogMapper.insert(logEntry);

        DeviceShadowResponse response = toResponse(shadow);
        safeBroadcastShadow(response);
        return response;
    }

    private Map<String, Object> calculateDelta(Map<String, Object> reported, Map<String, Object> desired) {
        Map<String, Object> delta = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : desired.entrySet()) {
            Object desiredValue = entry.getValue();
            Object reportedValue = reported.get(entry.getKey());
            if (!shadowValuesEqual(desiredValue, reportedValue)) {
                delta.put(entry.getKey(), desiredValue);
            }
        }
        return delta;
    }

    private boolean shadowValuesEqual(Object desiredValue, Object reportedValue) {
        if (desiredValue instanceof Number desiredNumber && reportedValue instanceof Number reportedNumber) {
            return new BigDecimal(desiredNumber.toString())
                    .compareTo(new BigDecimal(reportedNumber.toString())) == 0;
        }
        return Objects.equals(desiredValue, reportedValue);
    }

    private Map<String, Object> parseShadowRoot(String shadowData) {
        try {
            return objectMapper.readValue(shadowData, new TypeReference<Map<String, Object>>() {});
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "invalid shadow data");
        }
    }

    private Device requireDevice(String deviceId) {
        Device device = deviceMapper.selectById(deviceId);
        if (device == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "device not found");
        }
        return device;
    }

    private DeviceShadow requireShadow(String deviceId) {
        DeviceShadow shadow = deviceShadowMapper.selectById(deviceId);
        if (shadow == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "device shadow not found");
        }
        return shadow;
    }

    private DeviceShadowResponse toResponse(DeviceShadow shadow) {
        return new DeviceShadowResponse(
                shadow.getDeviceId(),
                shadow.getShadowData(),
                shadow.getVersion(),
                shadow.getUpdatedTime()
        );
    }

    private void safeBroadcastShadow(DeviceShadowResponse response) {
        try {
            realtimeMessageService.broadcastShadow(response);
        } catch (Exception ex) {
            log.warn("Failed to broadcast shadow update", ex);
        }
    }
}
