package com.example.iotplatform.log.controller;

import com.example.iotplatform.common.ApiResponse;
import com.example.iotplatform.log.dto.DeviceConnectLogResponse;
import com.example.iotplatform.log.service.DeviceConnectLogService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
public class DeviceConnectLogController {

    private final DeviceConnectLogService connectLogService;

    public DeviceConnectLogController(DeviceConnectLogService connectLogService) {
        this.connectLogService = connectLogService;
    }

    @GetMapping("/api/connect-logs")
    public ApiResponse<List<DeviceConnectLogResponse>> listAll(
            @RequestParam(required = false) Integer limit) {
        return ApiResponse.success(connectLogService.listAll(limit));
    }

    @GetMapping("/api/devices/{deviceId}/connect-logs")
    public ApiResponse<List<DeviceConnectLogResponse>> listByDevice(
            @PathVariable String deviceId,
            @RequestParam(required = false) Integer limit) {
        return ApiResponse.success(connectLogService.listByDevice(deviceId, limit));
    }
}
