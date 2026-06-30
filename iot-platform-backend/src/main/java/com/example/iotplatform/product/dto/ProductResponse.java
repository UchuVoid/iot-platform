package com.example.iotplatform.product.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class ProductResponse {

    private String id;

    private String name;

    private String type;

    private String description;

    private long deviceCount;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
