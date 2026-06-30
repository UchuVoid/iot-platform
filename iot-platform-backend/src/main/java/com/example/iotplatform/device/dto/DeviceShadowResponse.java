package com.example.iotplatform.device.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class DeviceShadowResponse {

    private String deviceId;

    private String shadowData;

    private Integer version;

    private LocalDateTime updatedTime;
}
