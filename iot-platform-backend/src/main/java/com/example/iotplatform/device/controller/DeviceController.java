package com.example.iotplatform.device.controller;

import com.example.iotplatform.common.ApiResponse;
import com.example.iotplatform.device.dto.*;
import com.example.iotplatform.device.service.DeviceService;
import com.example.iotplatform.device.service.DeviceShadowService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/devices")
public class DeviceController {

    private final DeviceService deviceService;
    private final DeviceShadowService deviceShadowService;

    public DeviceController(DeviceService deviceService, DeviceShadowService deviceShadowService) {
        this.deviceService = deviceService;
        this.deviceShadowService = deviceShadowService;
    }

    @GetMapping
    public ApiResponse<List<DeviceResponse>> list(@RequestParam(required = false) String productId) {
        return ApiResponse.success(deviceService.listDevices(productId));
    }

    @PostMapping
    public ApiResponse<DeviceDetailResponse> create(@Valid @RequestBody DeviceCreateRequest request) {
        return ApiResponse.success(deviceService.createDevice(request));
    }

    /** Returns MQTT secret for connection setup; list endpoint does not expose secret. */
    @GetMapping("/{deviceId}")
    public ApiResponse<DeviceDetailResponse> get(@PathVariable String deviceId) {
        return ApiResponse.success(deviceService.getDevice(deviceId));
    }

    @PutMapping("/{deviceId}")
    public ApiResponse<DeviceDetailResponse> update(@PathVariable String deviceId,
                                                    @Valid @RequestBody DeviceUpdateRequest request) {
        return ApiResponse.success(deviceService.updateDevice(deviceId, request));
    }

    @DeleteMapping("/{deviceId}")
    public ApiResponse<Void> delete(@PathVariable String deviceId) {
        deviceService.deleteDevice(deviceId);
        return ApiResponse.success();
    }

    @GetMapping("/{deviceId}/shadow")
    public ApiResponse<DeviceShadowResponse> getShadow(@PathVariable String deviceId) {
        return ApiResponse.success(deviceShadowService.getShadow(deviceId));
    }

    @PutMapping("/{deviceId}/shadow/desired")
    public ApiResponse<DeviceShadowResponse> updateDesired(@PathVariable String deviceId,
                                                            @Valid @RequestBody DeviceShadowUpdateRequest request) {
        return ApiResponse.success(deviceShadowService.updateDesired(deviceId, request.getDesired()));
    }
}
