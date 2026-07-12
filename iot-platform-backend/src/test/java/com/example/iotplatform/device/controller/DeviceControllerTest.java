package com.example.iotplatform.device.controller;

import com.example.iotplatform.common.BusinessException;
import com.example.iotplatform.common.ErrorCode;
import com.example.iotplatform.common.GlobalExceptionHandler;
import com.example.iotplatform.device.dto.DeviceCreateRequest;
import com.example.iotplatform.device.dto.DeviceDetailResponse;
import com.example.iotplatform.device.dto.DeviceResponse;
import com.example.iotplatform.device.dto.DeviceShadowResponse;
import com.example.iotplatform.device.service.DeviceService;
import com.example.iotplatform.device.service.DeviceShadowService;
import com.example.iotplatform.device.support.DeviceShadowDefaults;
import com.example.iotplatform.security.JwtProperties;
import com.example.iotplatform.security.JwtTokenProvider;
import com.example.iotplatform.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DeviceController.class)
@Import({
        SecurityConfig.class,
        JwtTokenProvider.class,
        JwtProperties.class,
        GlobalExceptionHandler.class
})
@ActiveProfiles("test")
class DeviceControllerTest {

    private static final String DEVICE_ID = "DVC_TEST001";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private DeviceService deviceService;

    @MockBean
    private DeviceShadowService deviceShadowService;

    @Test
    void listDevicesReturnsSuccess() throws Exception {
        when(deviceService.listDevices(null)).thenReturn(List.of(
                new DeviceResponse(DEVICE_ID, "P_TEMP_SENSOR", "温湿度传感器", "sensor",
                        "TEMP-MOCK-001", "测试设备", "教学楼A区", "offline", null, null,
                        LocalDateTime.now(), LocalDateTime.now())
        ));

        mockMvc.perform(get("/api/devices")
                        .header("Authorization", bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].deviceId").value(DEVICE_ID))
                .andExpect(jsonPath("$.data[0].location").value("教学楼A区"))
                .andExpect(jsonPath("$.data[0].productName").value("温湿度传感器"));
    }

    @Test
    void listDevicesFiltersByProductId() throws Exception {
        when(deviceService.listDevices("P_TEMP_SENSOR")).thenReturn(List.of());

        mockMvc.perform(get("/api/devices")
                        .param("productId", "P_TEMP_SENSOR")
                        .header("Authorization", bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(deviceService).listDevices("P_TEMP_SENSOR");
    }

    @Test
    void createDeviceReturnsBadRequestWhenProductIdMissing() throws Exception {
        mockMvc.perform(post("/api/devices")
                        .header("Authorization", bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nodeId":"TEMP-MOCK-002","deviceName":"测试设备"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message", containsString("productId")));
    }

    @Test
    void createDeviceReturnsBadRequestWhenDeviceNameTooLong() throws Exception {
        mockMvc.perform(post("/api/devices")
                        .header("Authorization", bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productId": "P_TEMP_SENSOR",
                                  "nodeId": "TEMP-MOCK-002",
                                  "deviceName": "%s"
                                }
                                """.formatted("x".repeat(51))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message", containsString("deviceName")));
    }

    @Test
    void createDeviceReturnsDeviceIdAndSecret() throws Exception {
        when(deviceService.createDevice(any(DeviceCreateRequest.class))).thenReturn(
                new DeviceDetailResponse(DEVICE_ID, "P_TEMP_SENSOR", "温湿度传感器", "sensor",
                        "TEMP-MOCK-002", "测试设备", "教学楼A区",
                        "a1b2c3d4e5f6789012345678901234", "offline", null, null,
                        LocalDateTime.now(), LocalDateTime.now())
        );

        mockMvc.perform(post("/api/devices")
                        .header("Authorization", bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productId": "P_TEMP_SENSOR",
                                  "nodeId": "TEMP-MOCK-002",
                                  "deviceName": "测试温湿度设备02",
                                  "location": "教学楼A区"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.deviceId").value(DEVICE_ID))
                .andExpect(jsonPath("$.data.secret").value("a1b2c3d4e5f6789012345678901234"))
                .andExpect(jsonPath("$.data.location").value("教学楼A区"))
                .andExpect(jsonPath("$.data.productName").value("温湿度传感器"))
                .andExpect(jsonPath("$.data.status").value("offline"));
    }

    @Test
    void getDeviceReturnsDetail() throws Exception {
        when(deviceService.getDevice(DEVICE_ID)).thenReturn(
                new DeviceDetailResponse(DEVICE_ID, "P_TEMP_SENSOR", "温湿度传感器", "sensor",
                        "TEMP-MOCK-001", "测试设备", "教学楼A区", "secret123", "offline", null, null,
                        LocalDateTime.now(), LocalDateTime.now())
        );

        mockMvc.perform(get("/api/devices/{deviceId}", DEVICE_ID)
                        .header("Authorization", bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.deviceId").value(DEVICE_ID))
                .andExpect(jsonPath("$.data.location").value("教学楼A区"))
                .andExpect(jsonPath("$.data.secret").value("secret123"));
    }

    @Test
    void updateDeviceReturnsSuccess() throws Exception {
        when(deviceService.updateDevice(eq(DEVICE_ID), any())).thenReturn(
                new DeviceDetailResponse(DEVICE_ID, "P_TEMP_SENSOR", "温湿度传感器", "sensor",
                        "TEMP-MOCK-001", "新名称", "实验室B区", "secret123", "offline", null, null,
                        LocalDateTime.now(), LocalDateTime.now())
        );

        mockMvc.perform(put("/api/devices/{deviceId}", DEVICE_ID)
                        .header("Authorization", bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"deviceName":"新名称","location":"实验室B区"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.deviceName").value("新名称"))
                .andExpect(jsonPath("$.data.location").value("实验室B区"));
    }

    @Test
    void deleteDeviceReturnsSuccess() throws Exception {
        mockMvc.perform(delete("/api/devices/{deviceId}", DEVICE_ID)
                        .header("Authorization", bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(deviceService).deleteDevice(DEVICE_ID);
    }

    @Test
    void getShadowReturnsSuccess() throws Exception {
        when(deviceShadowService.getShadow(DEVICE_ID)).thenReturn(
                new DeviceShadowResponse(
                        DEVICE_ID,
                        DeviceShadowDefaults.INITIAL_SHADOW_DATA,
                        DeviceShadowDefaults.INITIAL_VERSION,
                        LocalDateTime.now()
                )
        );

        mockMvc.perform(get("/api/devices/{deviceId}/shadow", DEVICE_ID)
                        .header("Authorization", bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.deviceId").value(DEVICE_ID))
                .andExpect(jsonPath("$.data.version").value(1));
    }

    @Test
    void getShadowReturnsNotFoundWhenDeviceMissing() throws Exception {
        when(deviceShadowService.getShadow("missing"))
                .thenThrow(new BusinessException(ErrorCode.NOT_FOUND, "device not found"));

        mockMvc.perform(get("/api/devices/{deviceId}/shadow", "missing")
                        .header("Authorization", bearerToken()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404))
                .andExpect(jsonPath("$.message").value("device not found"));
    }

    @Test
    void updateDesiredReturnsSuccess() throws Exception {
        when(deviceShadowService.updateDesired(eq(DEVICE_ID), any())).thenReturn(
                new DeviceShadowResponse(
                        DEVICE_ID,
                        "{\"state\":{\"reported\":{},\"desired\":{\"switch\":true},\"delta\":{\"switch\":true}}}",
                        2,
                        LocalDateTime.now()
                )
        );

        mockMvc.perform(put("/api/devices/{deviceId}/shadow/desired", DEVICE_ID)
                        .header("Authorization", bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"desired":"{\\"switch\\":true}"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.version").value(2));
    }

    private String bearerToken() {
        return "Bearer " + jwtTokenProvider.generateToken(1L, "admin", "admin");
    }
}
