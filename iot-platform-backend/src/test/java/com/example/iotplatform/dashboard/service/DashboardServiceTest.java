package com.example.iotplatform.dashboard.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.iotplatform.alert.dto.AlertRecordResponse;
import com.example.iotplatform.alert.entity.AlertRecord;
import com.example.iotplatform.alert.mapper.AlertRecordMapper;
import com.example.iotplatform.alert.service.AlertRecordService;
import com.example.iotplatform.command.entity.CommandLog;
import com.example.iotplatform.command.mapper.CommandLogMapper;
import com.example.iotplatform.device.mapper.DeviceMapper;
import com.example.iotplatform.product.mapper.ProductMapper;
import com.example.iotplatform.telemetry.entity.TelemetryLatest;
import com.example.iotplatform.telemetry.mapper.TelemetryLatestMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private DeviceMapper deviceMapper;

    @Mock
    private ProductMapper productMapper;

    @Mock
    private AlertRecordMapper alertRecordMapper;

    @Mock
    private TelemetryLatestMapper telemetryLatestMapper;

    @Mock
    private CommandLogMapper commandLogMapper;

    @Mock
    private AlertRecordService alertRecordService;

    @InjectMocks
    private DashboardService dashboardService;

    @Test
    void getSummaryReturnsAggregateCountsAndLatestLists() {
        when(deviceMapper.selectCount(null)).thenReturn(2L);
        when(deviceMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);
        when(productMapper.selectCount(null)).thenReturn(2L);
        when(alertRecordMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        TelemetryLatest latest = new TelemetryLatest();
        latest.setDeviceId("DVC_TEMP_001");
        latest.setProductId("P_TEMP_SENSOR");
        latest.setPayload("{\"temperature\":31.5}");
        latest.setReportedTime(LocalDateTime.now());
        when(telemetryLatestMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(latest));

        AlertRecord alertRecord = new AlertRecord();
        alertRecord.setId(1L);
        alertRecord.setDeviceId("DVC_TEMP_001");
        alertRecord.setStatus("pending");
        when(alertRecordMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(alertRecord));
        when(alertRecordService.toResponse(alertRecord)).thenReturn(
                new AlertRecordResponse(1L, "DVC_TEMP_001", "P_TEMP_SENSOR", "RULE_HIGH_TEMP",
                        "temperature", "31.5", "高温告警", "pending",
                        LocalDateTime.now(), null, null)
        );

        CommandLog commandLog = new CommandLog();
        commandLog.setCommandId("CMD_DEMO_001");
        commandLog.setDeviceId("DVC_LIGHT_001");
        commandLog.setStatus("success");
        commandLog.setRequestTime(LocalDateTime.now());
        when(commandLogMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(commandLog));

        var summary = dashboardService.getSummary();

        assertThat(summary.getDeviceTotal()).isEqualTo(2);
        assertThat(summary.getOnlineDeviceCount()).isEqualTo(1);
        assertThat(summary.getProductTotal()).isEqualTo(2);
        assertThat(summary.getTodayAlertCount()).isEqualTo(1);
        assertThat(summary.getLatestTelemetry()).hasSize(1);
        assertThat(summary.getLatestAlerts()).hasSize(1);
        assertThat(summary.getLatestCommands()).hasSize(1);
    }
}
