package com.example.iotplatform.telemetry.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class TelemetryRecordResponse {

    private Long id;

    private String deviceId;

    private String productId;

    private String payload;

    private LocalDateTime reportedTime;
}
