package com.example.iotplatform.device.support;

public final class DeviceShadowDefaults {

    public static final String INITIAL_SHADOW_DATA = """
            {"state":{"reported":{},"desired":{},"delta":{}}}
            """;

    public static final int INITIAL_VERSION = 1;

    private DeviceShadowDefaults() {
    }
}
