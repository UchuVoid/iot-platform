package com.example.iotplatform.product.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ThingPropertyResponse {

    private String id;

    private String productId;

    private String name;

    private String identifier;

    private String dataType;

    private String minValue;

    private String maxValue;

    private String unit;

    private String accessMode;
}
