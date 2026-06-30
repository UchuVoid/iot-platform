package com.example.iotplatform.product.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ThingServiceRequest {

    @NotBlank(message = "service name is required")
    private String name;

    @NotBlank(message = "service identifier is required")
    private String identifier;

    private String inputParams;

    private String outputParams;

    private String description;
}
