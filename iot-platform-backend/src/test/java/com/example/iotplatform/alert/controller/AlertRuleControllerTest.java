package com.example.iotplatform.alert.controller;

import com.example.iotplatform.alert.dto.AlertRuleRequest;
import com.example.iotplatform.alert.dto.AlertRuleResponse;
import com.example.iotplatform.alert.service.AlertRuleService;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AlertRuleController.class)
@Import({
        SecurityConfig.class,
        JwtTokenProvider.class,
        JwtProperties.class,
        GlobalExceptionHandler.class
})
@ActiveProfiles("test")
class AlertRuleControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private AlertRuleService alertRuleService;

    @Test
    void listRulesReturnsSuccess() throws Exception {
        when(alertRuleService.listRules()).thenReturn(List.of(
                new AlertRuleResponse("RULE_HIGH_TEMP", "P_TEMP_SENSOR", "temperature",
                        ">", "30", "高温告警", true, LocalDateTime.now(), LocalDateTime.now())
        ));

        mockMvc.perform(get("/api/alerts/rules")
                        .header("Authorization", bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].id").value("RULE_HIGH_TEMP"));
    }

    @Test
    void createRuleReturnsSuccess() throws Exception {
        when(alertRuleService.createRule(any(AlertRuleRequest.class))).thenReturn(
                new AlertRuleResponse("RULE_NEW001", "P_TEMP_SENSOR", "temperature",
                        ">", "30", "高温告警", true, LocalDateTime.now(), LocalDateTime.now())
        );

        mockMvc.perform(post("/api/alerts/rules")
                        .header("Authorization", bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "productId":"P_TEMP_SENSOR",
                                  "propertyIdentifier":"temperature",
                                  "operator":">",
                                  "threshold":"30",
                                  "alertContent":"高温告警"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value("RULE_NEW001"));
    }

    @Test
    void deleteRuleReturnsSuccess() throws Exception {
        mockMvc.perform(delete("/api/alerts/rules/{id}", "RULE_HIGH_TEMP")
                        .header("Authorization", bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(alertRuleService).deleteRule("RULE_HIGH_TEMP");
    }

    private String bearerToken() {
        return "Bearer " + jwtTokenProvider.generateToken(1L, "admin", "admin");
    }
}
