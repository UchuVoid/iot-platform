package com.example.iotplatform.alert.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class AlertRuleResponse {

    private String id;

    private String productId;

    private String propertyIdentifier;

    private String operator;

    private String threshold;

    private String alertContent;

    private Boolean enabled;

    private LocalDateTime createdTime;

    private LocalDateTime updatedTime;
}
