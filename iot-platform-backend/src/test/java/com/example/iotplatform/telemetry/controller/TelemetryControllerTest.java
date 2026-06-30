package com.example.iotplatform.telemetry.controller;

import com.example.iotplatform.common.GlobalExceptionHandler;
import com.example.iotplatform.security.JwtProperties;
import com.example.iotplatform.security.JwtTokenProvider;
import com.example.iotplatform.security.SecurityConfig;
import com.example.iotplatform.telemetry.dto.TelemetryLatestResponse;
import com.example.iotplatform.telemetry.dto.TelemetryRecordResponse;
import com.example.iotplatform.telemetry.service.TelemetryService;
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

@WebMvcTest(TelemetryController.class)
@Import({
        SecurityConfig.class,
        JwtTokenProvider.class,
        JwtProperties.class,
        GlobalExceptionHandler.class
})
@ActiveProfiles("test")
class TelemetryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private TelemetryService telemetryService;

    @Test
    void getLatestReturnsSuccess() throws Exception {
        when(telemetryService.getLatest("DVC_TEMP_001")).thenReturn(
                new TelemetryLatestResponse("DVC_TEMP_001", "P_TEMP_SENSOR",
                        "{\"temperature\":31.5}", LocalDateTime.now())
        );

        mockMvc.perform(get("/api/telemetry/latest/{deviceId}", "DVC_TEMP_001")
                        .header("Authorization", bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.deviceId").value("DVC_TEMP_001"));
    }

    @Test
    void listHistoryReturnsSuccess() throws Exception {
        when(telemetryService.listHistory("DVC_TEMP_001", 100)).thenReturn(List.of(
                new TelemetryRecordResponse(1L, "DVC_TEMP_001", "P_TEMP_SENSOR",
                        "{\"temperature\":31.5}", LocalDateTime.now())
        ));

        mockMvc.perform(get("/api/telemetry/history/{deviceId}", "DVC_TEMP_001")
                        .param("limit", "100")
                        .header("Authorization", bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].deviceId").value("DVC_TEMP_001"));
    }

    private String bearerToken() {
        return "Bearer " + jwtTokenProvider.generateToken(1L, "admin", "admin");
    }
}
