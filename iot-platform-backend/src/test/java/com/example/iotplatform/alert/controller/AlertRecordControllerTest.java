package com.example.iotplatform.alert.controller;

import com.example.iotplatform.alert.dto.AlertRecordResponse;
import com.example.iotplatform.alert.service.AlertRecordService;
import com.example.iotplatform.common.GlobalExceptionHandler;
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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AlertRecordController.class)
@Import({
        SecurityConfig.class,
        JwtTokenProvider.class,
        JwtProperties.class,
        GlobalExceptionHandler.class
})
@ActiveProfiles("test")
class AlertRecordControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private AlertRecordService alertRecordService;

    @Test
    void listRecordsReturnsSuccess() throws Exception {
        when(alertRecordService.listRecords("pending", "DVC_TEMP_001", 100)).thenReturn(List.of(
                new AlertRecordResponse(1L, "DVC_TEMP_001", "P_TEMP_SENSOR", "RULE_HIGH_TEMP",
                        "temperature", "31.5", "高温告警", "pending",
                        LocalDateTime.now(), null, null)
        ));

        mockMvc.perform(get("/api/alerts/records")
                        .param("status", "pending")
                        .param("deviceId", "DVC_TEMP_001")
                        .param("limit", "100")
                        .header("Authorization", bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].status").value("pending"));
    }

    @Test
    void confirmRecordReturnsSuccess() throws Exception {
        when(alertRecordService.confirmRecord(any(), any())).thenReturn(
                new AlertRecordResponse(1L, "DVC_TEMP_001", "P_TEMP_SENSOR", "RULE_HIGH_TEMP",
                        "temperature", "31.5", "高温告警", "confirmed",
                        LocalDateTime.now(), LocalDateTime.now(), "已处理")
        );

        mockMvc.perform(put("/api/alerts/records/{id}/confirm", 1L)
                        .header("Authorization", bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"remark":"已处理"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("confirmed"));
    }

    private String bearerToken() {
        return "Bearer " + jwtTokenProvider.generateToken(1L, "admin", "admin");
    }
}
