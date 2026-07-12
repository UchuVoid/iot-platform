package com.example.iotplatform.dashboard.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ProductTypeStatResponse {

    private String type;

    private long deviceCount;
}
