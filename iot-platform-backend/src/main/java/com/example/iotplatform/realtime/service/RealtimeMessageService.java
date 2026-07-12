package com.example.iotplatform.realtime.service;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
public class RealtimeMessageService {

    public static final String TOPIC_TELEMETRY = "/topic/telemetry";
    public static final String TOPIC_SHADOW = "/topic/shadow";
    public static final String TOPIC_ALERTS = "/topic/alerts";
    public static final String TOPIC_COMMANDS = "/topic/commands";
    public static final String TOPIC_DASHBOARD = "/topic/dashboard";
    public static final String TOPIC_DEVICES = "/topic/devices";

    private final SimpMessagingTemplate messagingTemplate;

    public RealtimeMessageService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void broadcastTelemetry(Object payload) {
        messagingTemplate.convertAndSend(TOPIC_TELEMETRY, payload);
    }

    public void broadcastShadow(Object payload) {
        messagingTemplate.convertAndSend(TOPIC_SHADOW, payload);
    }

    public void broadcastAlert(Object payload) {
        messagingTemplate.convertAndSend(TOPIC_ALERTS, payload);
    }

    public void broadcastCommand(Object payload) {
        messagingTemplate.convertAndSend(TOPIC_COMMANDS, payload);
    }

    public void broadcastDashboard(Object payload) {
        messagingTemplate.convertAndSend(TOPIC_DASHBOARD, payload);
    }

    public void broadcastDevice(Object payload) {
        messagingTemplate.convertAndSend(TOPIC_DEVICES, payload);
    }
}
