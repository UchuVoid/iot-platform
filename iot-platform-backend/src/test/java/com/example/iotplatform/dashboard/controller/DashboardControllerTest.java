package com.example.iotplatform.dashboard.controller;

import com.example.iotplatform.alert.dto.AlertRecordResponse;
import com.example.iotplatform.command.dto.CommandLogResponse;
import com.example.iotplatform.common.GlobalExceptionHandler;
import com.example.iotplatform.dashboard.dto.ConnectTrendResponse;
import com.example.iotplatform.dashboard.dto.DashboardSummaryResponse;
import com.example.iotplatform.dashboard.dto.ProductTypeStatResponse;
import com.example.iotplatform.dashboard.service.DashboardService;
import com.example.iotplatform.security.JwtProperties;
import com.example.iotplatform.security.JwtTokenProvider;
import com.example.iotplatform.security.SecurityConfig;
import com.example.iotplatform.telemetry.dto.TelemetryLatestResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DashboardController.class)
@Import({
        SecurityConfig.class,
        JwtTokenProvider.class,
        JwtProperties.class,
        GlobalExceptionHandler.class
})
@ActiveProfiles("test")
class DashboardControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private DashboardService dashboardService;

    @Test
    void summaryReturnsSuccess() throws Exception {
        when(dashboardService.getSummary()).thenReturn(
                new DashboardSummaryResponse(
                        2, 1, 2, 1,
                        List.of(new TelemetryLatestResponse("DVC_TEMP_001", "P_TEMP_SENSOR",
                                "{\"temperature\":31.5}", LocalDateTime.now())),
                        List.of(new AlertRecordResponse(1L, "DVC_TEMP_001", "P_TEMP_SENSOR", "RULE_HIGH_TEMP",
                                "temperature", "31.5", "高温告警", "pending",
                                LocalDateTime.now(), null, null)),
                        List.of(new CommandLogResponse("CMD_DEMO_001", "DVC_LIGHT_001", "setBrightness", "设置亮度",
                                "{}", "success", "{}", LocalDateTime.now(), LocalDateTime.now())),
                        List.of(new ProductTypeStatResponse("sensor", 1), new ProductTypeStatResponse("actuator", 1)),
                        List.of(new ConnectTrendResponse("2026-07-01", 1, 0))
                )
        );

        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.deviceTotal").value(2))
                .andExpect(jsonPath("$.data.onlineDeviceCount").value(1));
    }

    private String bearerToken() {
        return "Bearer " + jwtTokenProvider.generateToken(1L, "admin", "admin");
    }
}
