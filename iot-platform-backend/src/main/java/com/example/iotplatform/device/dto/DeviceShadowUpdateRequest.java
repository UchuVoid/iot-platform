package com.example.iotplatform.device.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DeviceShadowUpdateRequest {

    @NotBlank(message = "desired must not be blank")
    private String desired;
}
