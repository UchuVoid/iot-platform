package com.example.iotplatform.mqtt.config;

import io.moquette.broker.Server;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

@Component
public class MqttBrokerLifecycle {

    private final AtomicBoolean running = new AtomicBoolean(false);

    public boolean isRunning() {
        return running.get();
    }

    public void markStarted() {
        running.set(true);
    }

    public void markStopped() {
        running.set(false);
    }

    /** Stops the broker at most once, safe for {@code @PreDestroy} and shutdown hooks. */
    public void stopServer(Server server) {
        if (running.compareAndSet(true, false)) {
            server.stopServer();
        }
    }
}
