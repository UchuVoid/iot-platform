package com.example.iotplatform.alert.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.iotplatform.alert.dto.AlertConfirmRequest;
import com.example.iotplatform.alert.dto.AlertRecordResponse;
import com.example.iotplatform.alert.entity.AlertRecord;
import com.example.iotplatform.alert.mapper.AlertRecordMapper;
import com.example.iotplatform.common.BusinessException;
import com.example.iotplatform.common.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AlertRecordService {

    private final AlertRecordMapper alertRecordMapper;

    public AlertRecordService(AlertRecordMapper alertRecordMapper) {
        this.alertRecordMapper = alertRecordMapper;
    }

    public List<AlertRecordResponse> listRecords(String status, String deviceId, Integer limit) {
        int effectiveLimit = clampLimit(limit);

        LambdaQueryWrapper<AlertRecord> wrapper = new LambdaQueryWrapper<AlertRecord>()
                .orderByDesc(AlertRecord::getAlertTime)
                .last("LIMIT " + effectiveLimit);

        if (status != null && !status.isBlank()) {
            wrapper.eq(AlertRecord::getStatus, status);
        }
        if (deviceId != null && !deviceId.isBlank()) {
            wrapper.eq(AlertRecord::getDeviceId, deviceId);
        }

        return alertRecordMapper.selectList(wrapper).stream().map(this::toResponse).toList();
    }

    @Transactional
    public AlertRecordResponse confirmRecord(Long id, AlertConfirmRequest request) {
        AlertRecord record = alertRecordMapper.selectById(id);
        if (record == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "alert record not found");
        }

        record.setStatus("confirmed");
        record.setConfirmedTime(LocalDateTime.now());
        if (request != null) {
            record.setRemark(request.getRemark());
        }
        alertRecordMapper.updateById(record);
        return toResponse(record);
    }

    public AlertRecordResponse toResponse(AlertRecord record) {
        return new AlertRecordResponse(
                record.getId(),
                record.getDeviceId(),
                record.getProductId(),
                record.getRuleId(),
                record.getPropertyIdentifier(),
                record.getActualValue(),
                record.getAlertContent(),
                record.getStatus(),
                record.getAlertTime(),
                record.getConfirmedTime(),
                record.getRemark()
        );
    }

    private int clampLimit(Integer limit) {
        if (limit == null) {
            return 100;
        }
        return Math.max(1, Math.min(500, limit));
    }
}
