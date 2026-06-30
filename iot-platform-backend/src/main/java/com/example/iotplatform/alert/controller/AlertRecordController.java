package com.example.iotplatform.alert.controller;

import com.example.iotplatform.alert.dto.AlertConfirmRequest;
import com.example.iotplatform.alert.dto.AlertRecordResponse;
import com.example.iotplatform.alert.service.AlertRecordService;
import com.example.iotplatform.common.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/alerts/records")
public class AlertRecordController {

    private final AlertRecordService alertRecordService;

    public AlertRecordController(AlertRecordService alertRecordService) {
        this.alertRecordService = alertRecordService;
    }

    @GetMapping
    public ApiResponse<List<AlertRecordResponse>> list(@RequestParam(required = false) String status,
                                                       @RequestParam(required = false) String deviceId,
                                                       @RequestParam(required = false) Integer limit) {
        return ApiResponse.success(alertRecordService.listRecords(status, deviceId, limit));
    }

    @PutMapping("/{id}/confirm")
    public ApiResponse<AlertRecordResponse> confirm(@PathVariable Long id,
                                                    @RequestBody(required = false) AlertConfirmRequest request) {
        return ApiResponse.success(alertRecordService.confirmRecord(id, request));
    }
}
