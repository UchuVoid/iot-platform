package com.example.iotplatform.log.controller;

import com.example.iotplatform.common.GlobalExceptionHandler;
import com.example.iotplatform.log.dto.DeviceConnectLogResponse;
import com.example.iotplatform.log.service.DeviceConnectLogService;
import com.example.iotplatform.security.JwtProperties;
import com.example.iotplatform.security.JwtTokenProvider;
import com.example.iotplatform.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DeviceConnectLogController.class)
@Import({
        SecurityConfig.class,
        JwtTokenProvider.class,
        JwtProperties.class,
        GlobalExceptionHandler.class
})
@ActiveProfiles("test")
class DeviceConnectLogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private DeviceConnectLogService connectLogService;

    @Test
    void listAllRequiresAuthAndPassesLimit() throws Exception {
        DeviceConnectLogResponse log = new DeviceConnectLogResponse(
                1L, "DVC_TEMP_001", "online", LocalDateTime.now(), "DVC_TEMP_001", "connected");
        when(connectLogService.listAll(50)).thenReturn(List.of(log));

        mockMvc.perform(get("/api/connect-logs")
                        .param("limit", "50")
                        .header("Authorization", bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].eventType").value("online"));

        verify(connectLogService).listAll(50);
    }

    @Test
    void listAllReturnsUnauthorizedWithoutToken() throws Exception {
        mockMvc.perform(get("/api/connect-logs"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void listByDevicePassesDeviceIdAndLimit() throws Exception {
        when(connectLogService.listByDevice(eq("DVC_TEMP_001"), eq(20))).thenReturn(List.of());

        mockMvc.perform(get("/api/devices/{deviceId}/connect-logs", "DVC_TEMP_001")
                        .param("limit", "20")
                        .header("Authorization", bearerToken()))
                .andExpect(status().isOk());

        verify(connectLogService).listByDevice("DVC_TEMP_001", 20);
    }

    private String bearerToken() {
        return "Bearer " + jwtTokenProvider.generateToken(1L, "admin", "admin");
    }
}
