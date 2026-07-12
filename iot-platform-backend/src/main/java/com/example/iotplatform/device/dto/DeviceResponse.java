package com.example.iotplatform.device.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class DeviceResponse {

    private String deviceId;

    private String productId;

    private String productName;

    private String productType;

    private String nodeId;

    private String deviceName;

    private String location;

    private String status;

    private LocalDateTime lastOnlineTime;

    private LocalDateTime activatedTime;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
