package com.example.iotplatform.mqtt.config;

import io.moquette.broker.Server;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicReference;

@Component
public class MoquetteServerHolder {

    private final AtomicReference<Server> serverRef = new AtomicReference<>();

    public void register(Server server) {
        serverRef.set(server);
    }

    public Server getServer() {
        Server server = serverRef.get();
        if (server == null) {
            throw new IllegalStateException("Moquette server is not started");
        }
        return server;
    }

    public boolean isRegistered() {
        return serverRef.get() != null;
    }

    public void clear() {
        serverRef.set(null);
    }
}
