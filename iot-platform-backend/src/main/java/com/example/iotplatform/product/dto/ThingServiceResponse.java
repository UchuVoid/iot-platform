package com.example.iotplatform.product.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ThingServiceResponse {

    private String id;

    private String productId;

    private String name;

    private String identifier;

    private String inputParams;

    private String outputParams;

    private String description;
}
