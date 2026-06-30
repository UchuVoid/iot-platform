package com.example.iotplatform.product.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ThingEventResponse {

    private String id;

    private String productId;

    private String name;

    private String identifier;

    private String eventType;

    private String description;
}
