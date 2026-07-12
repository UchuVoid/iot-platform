package com.example.iotplatform.event.controller;

import com.example.iotplatform.common.ApiResponse;
import com.example.iotplatform.event.dto.DeviceEventLogResponse;
import com.example.iotplatform.event.service.DeviceEventService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class DeviceEventLogController {

    private final DeviceEventService deviceEventService;

    public DeviceEventLogController(DeviceEventService deviceEventService) {
        this.deviceEventService = deviceEventService;
    }

    @GetMapping("/api/events")
    public ApiResponse<List<DeviceEventLogResponse>> listAll(
            @RequestParam(required = false) Integer limit) {
        return ApiResponse.success(deviceEventService.listEvents(null, limit));
    }

    @GetMapping("/api/devices/{deviceId}/events")
    public ApiResponse<List<DeviceEventLogResponse>> listByDevice(
            @PathVariable String deviceId,
            @RequestParam(required = false) Integer limit) {
        return ApiResponse.success(deviceEventService.listEvents(deviceId, limit));
    }
}
