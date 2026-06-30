package com.example.iotplatform.alert.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
public class AlertRecordResponse {

    private Long id;

    private String deviceId;

    private String productId;

    private String ruleId;

    private String propertyIdentifier;

    private String actualValue;

    private String alertContent;

    private String status;

    private LocalDateTime alertTime;

    private LocalDateTime confirmedTime;

    private String remark;
}
