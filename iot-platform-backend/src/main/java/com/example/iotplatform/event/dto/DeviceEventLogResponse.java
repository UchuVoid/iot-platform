package com.example.iotplatform.event.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class DeviceEventLogResponse {

    private Long id;

    private String deviceId;

    private String productId;

    private String eventIdentifier;

    private String eventType;

    private String payload;

    private LocalDateTime eventTime;
}
