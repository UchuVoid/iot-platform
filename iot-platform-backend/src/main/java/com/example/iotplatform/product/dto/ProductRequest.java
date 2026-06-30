package com.example.iotplatform.product.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ProductRequest {

    @NotBlank(message = "product name is required")
    private String name;

    @NotBlank(message = "product type is required")
    private String type;

    private String description;
}
