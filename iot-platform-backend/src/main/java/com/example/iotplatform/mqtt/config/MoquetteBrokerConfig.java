package com.example.iotplatform.mqtt.config;

import com.example.iotplatform.mqtt.auth.MqttAuthenticator;
import com.example.iotplatform.mqtt.interceptor.MqttInterceptHandler;
import io.moquette.broker.Server;
import io.moquette.broker.config.IConfig;
import io.moquette.broker.config.MemoryConfig;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

import java.util.List;
import java.util.Properties;

@Slf4j
@Configuration
@ConditionalOnProperty(prefix = "iot.mqtt", name = "enabled", havingValue = "true")
public class MoquetteBrokerConfig {

    private final Server server = new Server();
    private final MqttProperties properties;
    private final MqttAuthenticator authenticator;
    private final MqttInterceptHandler interceptHandler;
    private final MqttBrokerLifecycle lifecycle;

    private final MoquetteServerHolder serverHolder;

    public MoquetteBrokerConfig(MqttProperties properties,
                                MqttAuthenticator authenticator,
                                MqttInterceptHandler interceptHandler,
                                MqttBrokerLifecycle lifecycle,
                                MoquetteServerHolder serverHolder) {
        this.properties = properties;
        this.authenticator = authenticator;
        this.interceptHandler = interceptHandler;
        this.lifecycle = lifecycle;
        this.serverHolder = serverHolder;
    }

    @PostConstruct
    public void start() {
        try {
            Properties props = new Properties();
            props.setProperty(IConfig.HOST_PROPERTY_NAME, properties.getHost());
            props.setProperty(IConfig.PORT_PROPERTY_NAME, String.valueOf(properties.getPort()));
            props.setProperty(IConfig.ALLOW_ANONYMOUS_PROPERTY_NAME, "false");

            if (properties.getWebsocketPort() != null) {
                props.setProperty(IConfig.WEB_SOCKET_PORT_PROPERTY_NAME, String.valueOf(properties.getWebsocketPort()));
            }
            if (properties.getWebsocketPath() != null) {
                props.setProperty(IConfig.WEB_SOCKET_PATH_PROPERTY_NAME, properties.getWebsocketPath());
            }

            props.setProperty(IConfig.PERSISTENCE_ENABLED_PROPERTY_NAME,
                    String.valueOf(properties.isPersistenceEnabled()));
            if (properties.isPersistenceEnabled() && properties.getDataPath() != null) {
                props.setProperty(IConfig.DATA_PATH_PROPERTY_NAME, properties.getDataPath());
            }

            IConfig config = new MemoryConfig(props);
            server.startServer(config, List.of(interceptHandler), null, authenticator, null);
            serverHolder.register(server);
            lifecycle.markStarted();

            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    lifecycle.stopServer(server);
                    log.info("Moquette MQTT broker stopped via shutdown hook");
                } catch (Exception e) {
                    log.warn("Failed to stop Moquette during JVM shutdown", e);
                }
            }, "moquette-shutdown-hook"));

            log.info("Moquette MQTT broker started on {}:{} (WebSocket port: {})",
                    properties.getHost(), properties.getPort(), properties.getWebsocketPort());
        } catch (Exception e) {
            lifecycle.markStopped();
            log.error("Failed to start Moquette MQTT broker on {}:{} — HTTP API will continue without MQTT",
                    properties.getHost(), properties.getPort(), e);
        }
    }

    @PreDestroy
    public void stop() {
        lifecycle.stopServer(server);
        serverHolder.clear();
        log.info("Moquette MQTT broker stopped");
    }
}
