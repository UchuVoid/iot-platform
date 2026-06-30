package com.example.iotplatform.mqtt.interceptor;



import com.example.iotplatform.command.service.CommandService;

import com.example.iotplatform.common.BusinessException;

import com.example.iotplatform.event.service.DeviceEventService;

import com.example.iotplatform.mqtt.dto.MqttTopicMatch;

import com.example.iotplatform.mqtt.service.MqttDeviceSessionService;

import com.example.iotplatform.mqtt.service.MqttTopicRouter;

import com.example.iotplatform.telemetry.service.TelemetryService;

import io.moquette.interception.AbstractInterceptHandler;

import io.moquette.interception.messages.InterceptConnectMessage;

import io.moquette.interception.messages.InterceptDisconnectMessage;

import io.moquette.interception.messages.InterceptPublishMessage;

import lombok.extern.slf4j.Slf4j;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import org.springframework.stereotype.Component;



import java.nio.charset.StandardCharsets;



@Slf4j

@Component

@ConditionalOnProperty(prefix = "iot.mqtt", name = "enabled", havingValue = "true")

public class MqttInterceptHandler extends AbstractInterceptHandler {



    private final MqttDeviceSessionService sessionService;

    private final MqttTopicRouter topicRouter;

    private final TelemetryService telemetryService;

    private final DeviceEventService deviceEventService;

    private final CommandService commandService;



    public MqttInterceptHandler(MqttDeviceSessionService sessionService,

                                MqttTopicRouter topicRouter,

                                TelemetryService telemetryService,

                                DeviceEventService deviceEventService,

                                CommandService commandService) {

        this.sessionService = sessionService;

        this.topicRouter = topicRouter;

        this.telemetryService = telemetryService;

        this.deviceEventService = deviceEventService;

        this.commandService = commandService;

    }



    @Override

    public String getID() {

        return "iot-platform-mqtt-intercept-handler";

    }



    @Override

    public void onConnect(InterceptConnectMessage msg) {

        sessionService.markOnline(msg.getClientID());

    }



    @Override

    public void onDisconnect(InterceptDisconnectMessage msg) {

        sessionService.markOffline(msg.getClientID());

    }



    @Override

    public void onPublish(InterceptPublishMessage msg) {

        String topic = msg.getTopicName();

        String payload = msg.getPayload().toString(StandardCharsets.UTF_8);



        topicRouter.match(topic).ifPresent(match -> routeMessage(match, payload));

    }



    private void routeMessage(MqttTopicMatch match, String payload) {

        try {

            switch (match.getType()) {

                case TELEMETRY -> telemetryService.ingestTelemetry(

                        match.getProductId(), match.getDeviceId(), payload);

                case EVENT -> deviceEventService.ingestEvent(

                        match.getProductId(), match.getDeviceId(), payload);

                case COMMAND_RESPONSE -> commandService.handleCommandResponse(

                        match.getProductId(), match.getDeviceId(), payload);

                default -> {

                }

            }

        } catch (BusinessException ex) {

            log.warn("MQTT publish rejected: topic={}, message={}", match, ex.getMessage());

        } catch (Exception ex) {

            log.error("MQTT publish handling failed: topic={}", match, ex);

        }

    }



    @Override

    public void onSessionLoopError(Throwable error) {

        // no-op

    }

}


