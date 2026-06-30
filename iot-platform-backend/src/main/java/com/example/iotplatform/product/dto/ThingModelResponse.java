package com.example.iotplatform.product.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

@Data
@AllArgsConstructor
public class ThingModelResponse {

    private String productId;

    private List<ThingPropertyResponse> properties;

    private List<ThingServiceResponse> services;

    private List<ThingEventResponse> events;
}
