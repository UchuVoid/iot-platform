package com.example.iotplatform.alert.controller;

import com.example.iotplatform.alert.dto.AlertRuleRequest;
import com.example.iotplatform.alert.dto.AlertRuleResponse;
import com.example.iotplatform.alert.service.AlertRuleService;
import com.example.iotplatform.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/alerts/rules")
public class AlertRuleController {

    private final AlertRuleService alertRuleService;

    public AlertRuleController(AlertRuleService alertRuleService) {
        this.alertRuleService = alertRuleService;
    }

    @GetMapping
    public ApiResponse<List<AlertRuleResponse>> list() {
        return ApiResponse.success(alertRuleService.listRules());
    }

    @GetMapping("/{id}")
    public ApiResponse<AlertRuleResponse> get(@PathVariable String id) {
        return ApiResponse.success(alertRuleService.getRule(id));
    }

    @PostMapping
    public ApiResponse<AlertRuleResponse> create(@Valid @RequestBody AlertRuleRequest request) {
        return ApiResponse.success(alertRuleService.createRule(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<AlertRuleResponse> update(@PathVariable String id,
                                                 @Valid @RequestBody AlertRuleRequest request) {
        return ApiResponse.success(alertRuleService.updateRule(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable String id) {
        alertRuleService.deleteRule(id);
        return ApiResponse.success();
    }
}
