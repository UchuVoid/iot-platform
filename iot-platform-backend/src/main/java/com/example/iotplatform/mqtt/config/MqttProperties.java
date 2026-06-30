package com.example.iotplatform.mqtt.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "iot.mqtt")
public class MqttProperties {

    private boolean enabled = true;

    /** Bind address for the embedded broker (e.g. 0.0.0.0). */
    private String host;

    /** Hostname shown to API clients for MQTT.fx and similar tools. */
    private String accessHost = "localhost";

    private Integer port;

    private Integer websocketPort;

    private String websocketPath;

    /** When false, Moquette runs in-memory only (avoids H2 file locks during dev restarts). */
    private boolean persistenceEnabled = false;

    /** H2 store directory when persistence is enabled. */
    private String dataPath = "./data/moquette";
}
