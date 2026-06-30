package com.example.iotplatform.mqtt.controller;

import com.example.iotplatform.common.GlobalExceptionHandler;
import com.example.iotplatform.common.BusinessException;
import com.example.iotplatform.common.ErrorCode;
import com.example.iotplatform.mqtt.dto.MqttAccessResponse;
import com.example.iotplatform.mqtt.service.MqttAccessService;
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

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MqttAccessController.class)
@Import({
        SecurityConfig.class,
        JwtTokenProvider.class,
        JwtProperties.class,
        GlobalExceptionHandler.class
})
@ActiveProfiles("test")
class MqttAccessControllerTest {

    private static final String DEVICE_ID = "DVC_TEMP_001";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private MqttAccessService mqttAccessService;

    @Test
    void getAccessInfoReturnsConnectionParameters() throws Exception {
        when(mqttAccessService.getAccessInfo(DEVICE_ID)).thenReturn(new MqttAccessResponse(
                "localhost",
                1883,
                "MQTT 3.1.1",
                DEVICE_ID,
                DEVICE_ID,
                "temp-secret-001",
                "iot/P_TEMP_SENSOR/DVC_TEMP_001/telemetry",
                "iot/P_TEMP_SENSOR/DVC_TEMP_001/event",
                "iot/P_TEMP_SENSOR/DVC_TEMP_001/command/+",
                "iot/P_TEMP_SENSOR/DVC_TEMP_001/command/response",
                "iot/P_TEMP_SENSOR/DVC_TEMP_001/shadow/delta",
                "{\"temperature\":31.5,\"humidity\":66}",
                "{\"commandId\":\"CMD_DEMO_001\",\"status\":\"success\",\"result\":{\"message\":\"ok\"}}"
        ));

        mockMvc.perform(get("/api/mqtt/access/{deviceId}", DEVICE_ID)
                        .header("Authorization", bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.host").value("localhost"))
                .andExpect(jsonPath("$.data.port").value(1883))
                .andExpect(jsonPath("$.data.clientId").value(DEVICE_ID))
                .andExpect(jsonPath("$.data.username").value(DEVICE_ID))
                .andExpect(jsonPath("$.data.password").value("temp-secret-001"))
                .andExpect(jsonPath("$.data.telemetryTopic")
                        .value("iot/P_TEMP_SENSOR/DVC_TEMP_001/telemetry"))
                .andExpect(jsonPath("$.data.commandResponseTopic")
                        .value("iot/P_TEMP_SENSOR/DVC_TEMP_001/command/response"));
    }

    @Test
    void getAccessInfoReturnsNotFoundWhenDeviceMissing() throws Exception {
        when(mqttAccessService.getAccessInfo("missing"))
                .thenThrow(new BusinessException(ErrorCode.NOT_FOUND, "device not found"));

        mockMvc.perform(get("/api/mqtt/access/{deviceId}", "missing")
                        .header("Authorization", bearerToken()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404))
                .andExpect(jsonPath("$.message").value("device not found"));
    }

    private String bearerToken() {
        return "Bearer " + jwtTokenProvider.generateToken(1L, "admin", "admin");
    }
}
