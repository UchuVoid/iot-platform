package com.example.iotplatform.mqtt.service;

import com.example.iotplatform.mqtt.dto.MqttTopicMatch;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class MqttTopicRouterTest {

    private MqttTopicRouter topicRouter;

    @BeforeEach
    void setUp() {
        topicRouter = new MqttTopicRouter();
    }

    @Test
    void matchesTelemetryTopic() {
        Optional<MqttTopicMatch> match = topicRouter.match("iot/P_TEMP_SENSOR/DVC_TEMP_001/telemetry");

        assertThat(match).isPresent();
        assertThat(match.get().getType()).isEqualTo(MqttTopicMatch.Type.TELEMETRY);
        assertThat(match.get().getProductId()).isEqualTo("P_TEMP_SENSOR");
        assertThat(match.get().getDeviceId()).isEqualTo("DVC_TEMP_001");
    }

    @Test
    void matchesEventTopic() {
        Optional<MqttTopicMatch> match = topicRouter.match("iot/P_TEMP_SENSOR/DVC_TEMP_001/event");

        assertThat(match).isPresent();
        assertThat(match.get().getType()).isEqualTo(MqttTopicMatch.Type.EVENT);
    }

    @Test
    void matchesCommandResponseTopic() {
        Optional<MqttTopicMatch> match = topicRouter.match("iot/P_SMART_LIGHT/DVC_LIGHT_001/command/response");

        assertThat(match).isPresent();
        assertThat(match.get().getType()).isEqualTo(MqttTopicMatch.Type.COMMAND_RESPONSE);
    }

    @Test
    void ignoresShadowDeltaInboundTopic() {
        Optional<MqttTopicMatch> match = topicRouter.match("iot/P_SMART_LIGHT/DVC_LIGHT_001/shadow/delta");

        assertThat(match).isEmpty();
    }

    @Test
    void returnsEmptyForBadTopic() {
        Optional<MqttTopicMatch> match = topicRouter.match("bad/topic");

        assertThat(match).isEmpty();
    }
}
