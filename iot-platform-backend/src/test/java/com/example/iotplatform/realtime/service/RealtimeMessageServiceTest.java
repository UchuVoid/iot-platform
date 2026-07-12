package com.example.iotplatform.realtime.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RealtimeMessageServiceTest {

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    private RealtimeMessageService realtimeMessageService;

    @BeforeEach
    void setUp() {
        realtimeMessageService = new RealtimeMessageService(messagingTemplate);
    }

    @Test
    void broadcastTelemetrySendsToTopic() {
        Object payload = java.util.Map.of("deviceId", "DVC_TEMP_001");

        realtimeMessageService.broadcastTelemetry(payload);

        ArgumentCaptor<String> destinationCaptor = ArgumentCaptor.forClass(String.class);
        verify(messagingTemplate).convertAndSend(destinationCaptor.capture(), org.mockito.ArgumentMatchers.eq(payload));
        assertThat(destinationCaptor.getValue()).isEqualTo(RealtimeMessageService.TOPIC_TELEMETRY);
    }

    @Test
    void broadcastShadowSendsToTopic() {
        Object payload = java.util.Map.of("deviceId", "DVC_LIGHT_001");

        realtimeMessageService.broadcastShadow(payload);

        verify(messagingTemplate).convertAndSend(RealtimeMessageService.TOPIC_SHADOW, payload);
    }

    @Test
    void broadcastAlertSendsToTopic() {
        Object payload = java.util.Map.of("status", "pending");

        realtimeMessageService.broadcastAlert(payload);

        verify(messagingTemplate).convertAndSend(RealtimeMessageService.TOPIC_ALERTS, payload);
    }

    @Test
    void broadcastCommandSendsToTopic() {
        Object payload = java.util.Map.of("commandId", "CMD_DEMO_001");

        realtimeMessageService.broadcastCommand(payload);

        verify(messagingTemplate).convertAndSend(RealtimeMessageService.TOPIC_COMMANDS, payload);
    }

    @Test
    void broadcastDashboardSendsToTopic() {
        Object payload = java.util.Map.of("deviceTotal", 2);

        realtimeMessageService.broadcastDashboard(payload);

        verify(messagingTemplate).convertAndSend(RealtimeMessageService.TOPIC_DASHBOARD, payload);
    }

    @Test
    void broadcastDeviceSendsToTopic() {
        Object payload = java.util.Map.of("deviceId", "DVC_TEMP_001", "status", "online");

        realtimeMessageService.broadcastDevice(payload);

        verify(messagingTemplate).convertAndSend(RealtimeMessageService.TOPIC_DEVICES, payload);
    }
}
