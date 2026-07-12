package com.example.iotplatform.device.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class DeviceUpdateRequest {

    @NotBlank(message = "deviceName is required")
    @Size(max = 50, message = "deviceName must not exceed 50 characters")
    private String deviceName;

    @Size(max = 100, message = "location must not exceed 100 characters")
    private String location;
}
