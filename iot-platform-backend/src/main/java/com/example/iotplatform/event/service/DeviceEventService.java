package com.example.iotplatform.event.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.iotplatform.common.BusinessException;
import com.example.iotplatform.common.ErrorCode;
import com.example.iotplatform.device.entity.Device;
import com.example.iotplatform.device.mapper.DeviceMapper;
import com.example.iotplatform.event.dto.DeviceEventLogResponse;
import com.example.iotplatform.event.entity.DeviceEventLog;
import com.example.iotplatform.event.mapper.DeviceEventLogMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class DeviceEventService {

    private final DeviceMapper deviceMapper;
    private final DeviceEventLogMapper deviceEventLogMapper;
    private final ObjectMapper objectMapper;

    public DeviceEventService(DeviceMapper deviceMapper,
                              DeviceEventLogMapper deviceEventLogMapper,
                              ObjectMapper objectMapper) {
        this.deviceMapper = deviceMapper;
        this.deviceEventLogMapper = deviceEventLogMapper;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void ingestEvent(String productId, String deviceId, String payloadJson) {
        Device device = deviceMapper.selectById(deviceId);
        if (device == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "device not found");
        }
        if (!productId.equals(device.getProductId())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "topic productId does not match device");
        }

        Map<String, Object> payload;
        try {
            payload = objectMapper.readValue(payloadJson, new TypeReference<Map<String, Object>>() {});
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "event payload must be valid json object");
        }
        if (payload == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "event payload must be valid json object");
        }

        String eventIdentifier = payload.containsKey("eventIdentifier")
                ? String.valueOf(payload.get("eventIdentifier"))
                : "unknown";
        String eventType = payload.containsKey("eventType")
                ? String.valueOf(payload.get("eventType"))
                : "info";

        DeviceEventLog logEntry = new DeviceEventLog();
        logEntry.setDeviceId(deviceId);
        logEntry.setProductId(productId);
        logEntry.setEventIdentifier(eventIdentifier);
        logEntry.setEventType(eventType);
        logEntry.setPayload(payloadJson);
        logEntry.setEventTime(LocalDateTime.now());
        deviceEventLogMapper.insert(logEntry);
    }

    public List<DeviceEventLogResponse> listEvents(String deviceId, Integer limit) {
        int effectiveLimit = clampLimit(limit);
        LambdaQueryWrapper<DeviceEventLog> wrapper = new LambdaQueryWrapper<DeviceEventLog>()
                .orderByDesc(DeviceEventLog::getEventTime)
                .last("LIMIT " + effectiveLimit);
        if (deviceId != null && !deviceId.isBlank()) {
            wrapper.eq(DeviceEventLog::getDeviceId, deviceId);
        }
        return deviceEventLogMapper.selectList(wrapper).stream()
                .map(this::toResponse)
                .toList();
    }

    private DeviceEventLogResponse toResponse(DeviceEventLog log) {
        return new DeviceEventLogResponse(
                log.getId(),
                log.getDeviceId(),
                log.getProductId(),
                log.getEventIdentifier(),
                log.getEventType(),
                log.getPayload(),
                log.getEventTime()
        );
    }

    private int clampLimit(Integer limit) {
        if (limit == null) {
            return 100;
        }
        return Math.max(1, Math.min(500, limit));
    }
}
