package com.example.iotplatform.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class ThingEventRequest {

    @NotBlank(message = "event name is required")
    private String name;

    @NotBlank(message = "event identifier is required")
    private String identifier;

    @NotBlank(message = "event type is required")
    @Pattern(regexp = "info|warn|error", message = "eventType must be info, warn, or error")
    private String eventType;

    private String description;
}
