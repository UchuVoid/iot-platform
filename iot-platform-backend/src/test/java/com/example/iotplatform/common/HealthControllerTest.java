package com.example.iotplatform.common;

import com.example.iotplatform.controller.HealthController;
import com.example.iotplatform.mqtt.config.MqttBrokerLifecycle;
import com.example.iotplatform.mqtt.config.MqttProperties;
import com.example.iotplatform.security.JwtProperties;
import com.example.iotplatform.security.JwtTokenProvider;
import com.example.iotplatform.security.SecurityConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HealthController.class)
@Import({
        SecurityConfig.class,
        JwtTokenProvider.class,
        JwtProperties.class,
        MqttBrokerLifecycle.class
})
class HealthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MqttBrokerLifecycle mqttBrokerLifecycle;

    @MockBean
    private MqttProperties mqttProperties;

    @BeforeEach
    void setUp() {
        mqttBrokerLifecycle.markStopped();
    }

    @Test
    void returnsBackendHealthWithMqttDisabled() throws Exception {
        when(mqttProperties.isEnabled()).thenReturn(false);

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.status").value("UP"))
                .andExpect(jsonPath("$.data.service").value("iot-platform"))
                .andExpect(jsonPath("$.data.mqtt").value("DISABLED"));
    }

    @Test
    void reportsMqttDownWhenEnabledButBrokerNotRunning() throws Exception {
        when(mqttProperties.isEnabled()).thenReturn(true);

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mqtt").value("DOWN"));
    }

    @Test
    void reportsMqttUpWhenBrokerRunning() throws Exception {
        when(mqttProperties.isEnabled()).thenReturn(true);
        mqttBrokerLifecycle.markStarted();

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.mqtt").value("UP"));
    }
}
