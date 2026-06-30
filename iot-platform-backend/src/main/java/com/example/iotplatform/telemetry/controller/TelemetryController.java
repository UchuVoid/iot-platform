package com.example.iotplatform.telemetry.controller;

import com.example.iotplatform.common.ApiResponse;
import com.example.iotplatform.telemetry.dto.TelemetryLatestResponse;
import com.example.iotplatform.telemetry.dto.TelemetryRecordResponse;
import com.example.iotplatform.telemetry.service.TelemetryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/telemetry")
public class TelemetryController {

    private final TelemetryService telemetryService;

    public TelemetryController(TelemetryService telemetryService) {
        this.telemetryService = telemetryService;
    }

    @GetMapping("/latest/{deviceId}")
    public ApiResponse<TelemetryLatestResponse> getLatest(@PathVariable String deviceId) {
        return ApiResponse.success(telemetryService.getLatest(deviceId));
    }

    @GetMapping("/history/{deviceId}")
    public ApiResponse<List<TelemetryRecordResponse>> listHistory(@PathVariable String deviceId,
                                                                  @RequestParam(required = false) Integer limit) {
        return ApiResponse.success(telemetryService.listHistory(deviceId, limit));
    }
}
