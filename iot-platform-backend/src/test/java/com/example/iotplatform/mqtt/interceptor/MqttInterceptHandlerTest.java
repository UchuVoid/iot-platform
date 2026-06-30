package com.example.iotplatform.mqtt.interceptor;

import com.example.iotplatform.command.service.CommandService;
import com.example.iotplatform.event.service.DeviceEventService;
import com.example.iotplatform.mqtt.service.MqttDeviceSessionService;
import com.example.iotplatform.mqtt.service.MqttTopicRouter;
import com.example.iotplatform.telemetry.service.TelemetryService;
import io.moquette.interception.messages.InterceptPublishMessage;
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MqttInterceptHandlerTest {

    @Mock
    private MqttDeviceSessionService sessionService;

    @Mock
    private TelemetryService telemetryService;

    @Mock
    private DeviceEventService deviceEventService;

    @Mock
    private CommandService commandService;

    private MqttInterceptHandler interceptHandler;

    @BeforeEach
    void setUp() {
        interceptHandler = new MqttInterceptHandler(
                sessionService,
                new MqttTopicRouter(),
                telemetryService,
                deviceEventService,
                commandService
        );
    }

    @Test
    void onPublishRoutesTelemetry() {
        InterceptPublishMessage message = org.mockito.Mockito.mock(InterceptPublishMessage.class);
        when(message.getTopicName()).thenReturn("iot/P_TEMP_SENSOR/DVC_TEMP_001/telemetry");
        when(message.getPayload()).thenReturn(Unpooled.copiedBuffer(
                "{\"temperature\":31.5}".getBytes(StandardCharsets.UTF_8)));

        interceptHandler.onPublish(message);

        verify(telemetryService).ingestTelemetry("P_TEMP_SENSOR", "DVC_TEMP_001",
                "{\"temperature\":31.5}");
        verifyNoInteractions(deviceEventService, commandService);
    }

    @Test
    void onPublishRoutesEvent() {
        InterceptPublishMessage message = org.mockito.Mockito.mock(InterceptPublishMessage.class);
        when(message.getTopicName()).thenReturn("iot/P_TEMP_SENSOR/DVC_TEMP_001/event");
        when(message.getPayload()).thenReturn(Unpooled.copiedBuffer(
                "{\"eventIdentifier\":\"highTemperature\"}".getBytes(StandardCharsets.UTF_8)));

        interceptHandler.onPublish(message);

        verify(deviceEventService).ingestEvent("P_TEMP_SENSOR", "DVC_TEMP_001",
                "{\"eventIdentifier\":\"highTemperature\"}");
    }

    @Test
    void onPublishRoutesCommandResponse() {
        InterceptPublishMessage message = org.mockito.Mockito.mock(InterceptPublishMessage.class);
        when(message.getTopicName()).thenReturn("iot/P_SMART_LIGHT/DVC_LIGHT_001/command/response");
        when(message.getPayload()).thenReturn(Unpooled.copiedBuffer(
                "{\"commandId\":\"CMD_DEMO_001\",\"status\":\"success\"}".getBytes(StandardCharsets.UTF_8)));

        interceptHandler.onPublish(message);

        verify(commandService).handleCommandResponse("P_SMART_LIGHT", "DVC_LIGHT_001",
                "{\"commandId\":\"CMD_DEMO_001\",\"status\":\"success\"}");
    }
}
