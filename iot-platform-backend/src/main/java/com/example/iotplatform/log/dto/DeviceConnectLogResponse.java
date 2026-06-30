package com.example.iotplatform.log.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class DeviceConnectLogResponse {

    private Long id;

    private String deviceId;

    private String eventType;

    private LocalDateTime eventTime;

    private String clientId;

    private String reason;
}
