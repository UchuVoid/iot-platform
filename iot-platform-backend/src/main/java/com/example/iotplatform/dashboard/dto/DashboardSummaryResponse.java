package com.example.iotplatform.dashboard.dto;

import com.example.iotplatform.alert.dto.AlertRecordResponse;
import com.example.iotplatform.command.dto.CommandLogResponse;
import com.example.iotplatform.telemetry.dto.TelemetryLatestResponse;
import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class DashboardSummaryResponse {

    private long deviceTotal;

    private long onlineDeviceCount;

    private long productTotal;

    private long todayAlertCount;

    private List<TelemetryLatestResponse> latestTelemetry;

    private List<AlertRecordResponse> latestAlerts;

    private List<CommandLogResponse> latestCommands;

    private List<ProductTypeStatResponse> productTypeStats;

    private List<ConnectTrendResponse> connectTrends;
}
