package com.example.iotplatform.log.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.iotplatform.log.dto.DeviceConnectLogResponse;
import com.example.iotplatform.log.entity.DeviceConnectLog;
import com.example.iotplatform.log.mapper.DeviceConnectLogMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DeviceConnectLogService {

    private static final int DEFAULT_LIMIT = 100;
    private static final int MAX_LIMIT = 500;

    private final DeviceConnectLogMapper connectLogMapper;

    public DeviceConnectLogService(DeviceConnectLogMapper connectLogMapper) {
        this.connectLogMapper = connectLogMapper;
    }

    public List<DeviceConnectLogResponse> listAll(Integer limit) {
        return connectLogMapper.selectList(new LambdaQueryWrapper<DeviceConnectLog>()
                        .orderByDesc(DeviceConnectLog::getEventTime)
                        .last("LIMIT " + resolveLimit(limit)))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public List<DeviceConnectLogResponse> listByDevice(String deviceId, Integer limit) {
        return connectLogMapper.selectList(new LambdaQueryWrapper<DeviceConnectLog>()
                        .eq(DeviceConnectLog::getDeviceId, deviceId)
                        .orderByDesc(DeviceConnectLog::getEventTime)
                        .last("LIMIT " + resolveLimit(limit)))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    private int resolveLimit(Integer limit) {
        if (limit == null) {
            return DEFAULT_LIMIT;
        }
        return Math.min(Math.max(limit, 1), MAX_LIMIT);
    }

    private DeviceConnectLogResponse toResponse(DeviceConnectLog log) {
        return new DeviceConnectLogResponse(
                log.getId(),
                log.getDeviceId(),
                log.getEventType(),
                log.getEventTime(),
                log.getClientId(),
                log.getReason()
        );
    }
}
