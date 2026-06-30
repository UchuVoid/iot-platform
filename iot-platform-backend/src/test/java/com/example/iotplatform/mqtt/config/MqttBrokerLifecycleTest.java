package com.example.iotplatform.mqtt.config;

import io.moquette.broker.Server;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class MqttBrokerLifecycleTest {

    @Test
    void stopServerRunsAtMostOnce() {
        MqttBrokerLifecycle lifecycle = new MqttBrokerLifecycle();
        Server server = Mockito.mock(Server.class);

        lifecycle.markStarted();
        lifecycle.stopServer(server);
        lifecycle.stopServer(server);

        verify(server).stopServer();
    }

    @Test
    void stopServerSkipsWhenBrokerNeverStarted() {
        MqttBrokerLifecycle lifecycle = new MqttBrokerLifecycle();
        Server server = Mockito.mock(Server.class);

        lifecycle.stopServer(server);

        verify(server, never()).stopServer();
    }
}
