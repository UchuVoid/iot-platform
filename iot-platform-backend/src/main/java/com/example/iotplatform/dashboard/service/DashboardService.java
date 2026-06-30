package com.example.iotplatform.dashboard.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.iotplatform.alert.dto.AlertRecordResponse;
import com.example.iotplatform.alert.entity.AlertRecord;
import com.example.iotplatform.alert.mapper.AlertRecordMapper;
import com.example.iotplatform.alert.service.AlertRecordService;
import com.example.iotplatform.command.entity.CommandLog;
import com.example.iotplatform.command.mapper.CommandLogMapper;
import com.example.iotplatform.command.dto.CommandLogResponse;
import com.example.iotplatform.dashboard.dto.DashboardSummaryResponse;
import com.example.iotplatform.device.entity.Device;
import com.example.iotplatform.device.mapper.DeviceMapper;
import com.example.iotplatform.product.mapper.ProductMapper;
import com.example.iotplatform.telemetry.dto.TelemetryLatestResponse;
import com.example.iotplatform.telemetry.entity.TelemetryLatest;
import com.example.iotplatform.telemetry.mapper.TelemetryLatestMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
public class DashboardService {

    private static final int LATEST_LIST_SIZE = 10;

    private final DeviceMapper deviceMapper;
    private final ProductMapper productMapper;
    private final AlertRecordMapper alertRecordMapper;
    private final TelemetryLatestMapper telemetryLatestMapper;
    private final CommandLogMapper commandLogMapper;
    private final AlertRecordService alertRecordService;

    public DashboardService(DeviceMapper deviceMapper,
                            ProductMapper productMapper,
                            AlertRecordMapper alertRecordMapper,
                            TelemetryLatestMapper telemetryLatestMapper,
                            CommandLogMapper commandLogMapper,
                            AlertRecordService alertRecordService) {
        this.deviceMapper = deviceMapper;
        this.productMapper = productMapper;
        this.alertRecordMapper = alertRecordMapper;
        this.telemetryLatestMapper = telemetryLatestMapper;
        this.commandLogMapper = commandLogMapper;
        this.alertRecordService = alertRecordService;
    }

    public DashboardSummaryResponse getSummary() {
        long deviceTotal = deviceMapper.selectCount(null);
        long onlineDeviceCount = deviceMapper.selectCount(
                new LambdaQueryWrapper<Device>().eq(Device::getStatus, "online")
        );
        long productTotal = productMapper.selectCount(null);

        LocalDateTime startOfDay = LocalDateTime.of(LocalDate.now(), LocalTime.MIN);
        long todayAlertCount = alertRecordMapper.selectCount(
                new LambdaQueryWrapper<AlertRecord>().ge(AlertRecord::getAlertTime, startOfDay)
        );

        List<TelemetryLatestResponse> latestTelemetry = telemetryLatestMapper.selectList(
                new LambdaQueryWrapper<TelemetryLatest>()
                        .orderByDesc(TelemetryLatest::getReportedTime)
                        .last("LIMIT " + LATEST_LIST_SIZE)
        ).stream().map(this::toTelemetryResponse).toList();

        List<AlertRecordResponse> latestAlerts = alertRecordMapper.selectList(
                new LambdaQueryWrapper<AlertRecord>()
                        .orderByDesc(AlertRecord::getAlertTime)
                        .last("LIMIT " + LATEST_LIST_SIZE)
        ).stream().map(alertRecordService::toResponse).toList();

        List<CommandLogResponse> latestCommands = commandLogMapper.selectList(
                new LambdaQueryWrapper<CommandLog>()
                        .orderByDesc(CommandLog::getRequestTime)
                        .last("LIMIT " + LATEST_LIST_SIZE)
        ).stream().map(this::toCommandResponse).toList();

        return new DashboardSummaryResponse(
                deviceTotal,
                onlineDeviceCount,
                productTotal,
                todayAlertCount,
                latestTelemetry,
                latestAlerts,
                latestCommands
        );
    }

    private TelemetryLatestResponse toTelemetryResponse(TelemetryLatest latest) {
        return new TelemetryLatestResponse(
                latest.getDeviceId(),
                latest.getProductId(),
                latest.getPayload(),
                latest.getReportedTime()
        );
    }

    private CommandLogResponse toCommandResponse(CommandLog commandLog) {
        return new CommandLogResponse(
                commandLog.getCommandId(),
                commandLog.getDeviceId(),
                commandLog.getServiceIdentifier(),
                commandLog.getCommandName(),
                commandLog.getCommandParams(),
                commandLog.getStatus(),
                commandLog.getResult(),
                commandLog.getRequestTime(),
                commandLog.getResponseTime()
        );
    }
}
