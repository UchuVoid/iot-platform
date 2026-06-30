package com.example.iotplatform.alert.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AlertRuleRequest {

    @NotBlank(message = "productId must not be blank")
    private String productId;

    @NotBlank(message = "propertyIdentifier must not be blank")
    private String propertyIdentifier;

    @NotBlank(message = "operator must not be blank")
    private String operator;

    @NotBlank(message = "threshold must not be blank")
    private String threshold;

    @NotBlank(message = "alertContent must not be blank")
    private String alertContent;

    private Boolean enabled = true;
}
