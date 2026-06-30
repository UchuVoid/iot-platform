package com.example.iotplatform.log.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.iotplatform.log.dto.DeviceConnectLogResponse;
import com.example.iotplatform.log.entity.DeviceConnectLog;
import com.example.iotplatform.log.mapper.DeviceConnectLogMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DeviceConnectLogServiceTest {

    @Mock
    private DeviceConnectLogMapper connectLogMapper;

    @InjectMocks
    private DeviceConnectLogService connectLogService;

    @Test
    void listAllReturnsLogsOrderedByEventTimeDesc() {
        DeviceConnectLog older = buildLog(1L, "DVC_TEMP_001", "online", LocalDateTime.now().minusHours(2));
        DeviceConnectLog newer = buildLog(2L, "DVC_TEMP_001", "offline", LocalDateTime.now().minusHours(1));

        when(connectLogMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(newer, older));

        List<DeviceConnectLogResponse> responses = connectLogService.listAll(null);

        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).getId()).isEqualTo(2L);
        assertThat(responses.get(1).getId()).isEqualTo(1L);
    }

    @Test
    void listByDeviceReturnsOnlyMatchingDeviceLogs() {
        DeviceConnectLog log = buildLog(3L, "DVC_LIGHT_001", "online", LocalDateTime.now());

        when(connectLogMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(log));

        List<DeviceConnectLogResponse> responses = connectLogService.listByDevice("DVC_LIGHT_001", null);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).getDeviceId()).isEqualTo("DVC_LIGHT_001");
    }

    @Test
    void resolveLimitClampsToMax() {
        when(connectLogMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());

        connectLogService.listAll(9999);

        verify(connectLogMapper).selectList(argThat(wrapper ->
                wrapper.getCustomSqlSegment() != null && wrapper.getCustomSqlSegment().contains("LIMIT 500")));
    }

    private DeviceConnectLog buildLog(Long id, String deviceId, String eventType, LocalDateTime eventTime) {
        DeviceConnectLog log = new DeviceConnectLog();
        log.setId(id);
        log.setDeviceId(deviceId);
        log.setEventType(eventType);
        log.setEventTime(eventTime);
        log.setClientId(deviceId);
        log.setReason("test");
        return log;
    }
}
