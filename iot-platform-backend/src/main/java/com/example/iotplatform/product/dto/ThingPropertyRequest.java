package com.example.iotplatform.product.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class ThingPropertyRequest {

    @NotBlank(message = "property name is required")
    private String name;

    @NotBlank(message = "property identifier is required")
    private String identifier;

    @NotBlank(message = "data type is required")
    @Pattern(regexp = "int|double|boolean|string", message = "dataType must be int, double, boolean, or string")
    private String dataType;

    private String minValue;

    private String maxValue;

    private String unit;

    @NotBlank(message = "access mode is required")
    @Pattern(regexp = "read|read_write", message = "accessMode must be read or read_write")
    private String accessMode;
}
