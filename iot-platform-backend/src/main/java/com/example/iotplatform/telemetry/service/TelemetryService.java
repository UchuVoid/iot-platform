package com.example.iotplatform.telemetry.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.iotplatform.alert.dto.AlertRecordResponse;
import com.example.iotplatform.alert.service.AlertEvaluationService;
import com.example.iotplatform.common.BusinessException;
import com.example.iotplatform.common.ErrorCode;
import com.example.iotplatform.device.entity.Device;
import com.example.iotplatform.device.mapper.DeviceMapper;
import com.example.iotplatform.device.service.DeviceShadowService;
import com.example.iotplatform.realtime.service.RealtimeMessageService;
import com.example.iotplatform.telemetry.dto.TelemetryLatestResponse;
import com.example.iotplatform.telemetry.dto.TelemetryRecordResponse;
import com.example.iotplatform.telemetry.entity.TelemetryLatest;
import com.example.iotplatform.telemetry.entity.TelemetryRecord;
import com.example.iotplatform.telemetry.mapper.TelemetryLatestMapper;
import com.example.iotplatform.telemetry.mapper.TelemetryRecordMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class TelemetryService {

    private final DeviceMapper deviceMapper;
    private final TelemetryLatestMapper telemetryLatestMapper;
    private final TelemetryRecordMapper telemetryRecordMapper;
    private final TelemetryValidationService telemetryValidationService;
    private final DeviceShadowService deviceShadowService;
    private final AlertEvaluationService alertEvaluationService;
    private final RealtimeMessageService realtimeMessageService;
    private final ObjectMapper objectMapper;

    public TelemetryService(DeviceMapper deviceMapper,
                            TelemetryLatestMapper telemetryLatestMapper,
                            TelemetryRecordMapper telemetryRecordMapper,
                            TelemetryValidationService telemetryValidationService,
                            DeviceShadowService deviceShadowService,
                            AlertEvaluationService alertEvaluationService,
                            RealtimeMessageService realtimeMessageService,
                            ObjectMapper objectMapper) {
        this.deviceMapper = deviceMapper;
        this.telemetryLatestMapper = telemetryLatestMapper;
        this.telemetryRecordMapper = telemetryRecordMapper;
        this.telemetryValidationService = telemetryValidationService;
        this.deviceShadowService = deviceShadowService;
        this.alertEvaluationService = alertEvaluationService;
        this.realtimeMessageService = realtimeMessageService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public TelemetryLatestResponse ingestTelemetry(String productId, String deviceId, String payloadJson) {
        Device device = deviceMapper.selectById(deviceId);
        if (device == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "device not found");
        }
        if (!productId.equals(device.getProductId())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "topic productId does not match device");
        }

        Map<String, Object> payloadMap = telemetryValidationService.validate(productId, payloadJson);
        String normalizedPayload;
        try {
            normalizedPayload = objectMapper.writeValueAsString(payloadMap);
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "telemetry payload must be valid json object");
        }

        LocalDateTime now = LocalDateTime.now();

        TelemetryLatest latest = telemetryLatestMapper.selectById(deviceId);
        if (latest == null) {
            latest = new TelemetryLatest();
            latest.setDeviceId(deviceId);
            latest.setProductId(productId);
            latest.setPayload(normalizedPayload);
            latest.setReportedTime(now);
            telemetryLatestMapper.insert(latest);
        } else {
            latest.setProductId(productId);
            latest.setPayload(normalizedPayload);
            latest.setReportedTime(now);
            telemetryLatestMapper.updateById(latest);
        }

        TelemetryRecord record = new TelemetryRecord();
        record.setDeviceId(deviceId);
        record.setProductId(productId);
        record.setPayload(normalizedPayload);
        record.setReportedTime(now);
        telemetryRecordMapper.insert(record);

        deviceShadowService.mergeReported(deviceId, payloadMap);

        List<AlertRecordResponse> alerts = alertEvaluationService.evaluate(deviceId, productId, payloadMap);

        TelemetryLatestResponse response = toLatestResponse(latest);
        safeBroadcastTelemetry(response);
        for (AlertRecordResponse alert : alerts) {
            safeBroadcastAlert(alert);
        }

        return response;
    }

    public TelemetryLatestResponse getLatest(String deviceId) {
        TelemetryLatest latest = telemetryLatestMapper.selectById(deviceId);
        if (latest == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "telemetry not found");
        }
        return toLatestResponse(latest);
    }

    public List<TelemetryRecordResponse> listHistory(String deviceId, Integer limit) {
        int effectiveLimit = clampLimit(limit);

        List<TelemetryRecord> records = telemetryRecordMapper.selectList(
                new LambdaQueryWrapper<TelemetryRecord>()
                        .eq(TelemetryRecord::getDeviceId, deviceId)
                        .orderByDesc(TelemetryRecord::getReportedTime)
                        .last("LIMIT " + effectiveLimit)
        );

        return records.stream().map(this::toRecordResponse).toList();
    }

    private int clampLimit(Integer limit) {
        if (limit == null) {
            return 100;
        }
        return Math.max(1, Math.min(500, limit));
    }

    private TelemetryLatestResponse toLatestResponse(TelemetryLatest latest) {
        return new TelemetryLatestResponse(
                latest.getDeviceId(),
                latest.getProductId(),
                latest.getPayload(),
                latest.getReportedTime()
        );
    }

    private TelemetryRecordResponse toRecordResponse(TelemetryRecord record) {
        return new TelemetryRecordResponse(
                record.getId(),
                record.getDeviceId(),
                record.getProductId(),
                record.getPayload(),
                record.getReportedTime()
        );
    }

    private void safeBroadcastTelemetry(TelemetryLatestResponse response) {
        try {
            realtimeMessageService.broadcastTelemetry(response);
        } catch (Exception ex) {
            log.warn("Failed to broadcast telemetry update", ex);
        }
    }

    private void safeBroadcastAlert(AlertRecordResponse alert) {
        try {
            realtimeMessageService.broadcastAlert(alert);
        } catch (Exception ex) {
            log.warn("Failed to broadcast alert update", ex);
        }
    }
}
