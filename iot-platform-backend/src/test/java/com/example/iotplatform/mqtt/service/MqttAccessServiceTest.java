package com.example.iotplatform.mqtt.service;

import com.example.iotplatform.command.service.CommandService;
import com.example.iotplatform.common.BusinessException;
import com.example.iotplatform.common.ErrorCode;
import com.example.iotplatform.device.dto.DeviceDetailResponse;
import com.example.iotplatform.device.service.DeviceService;
import com.example.iotplatform.event.service.DeviceEventService;
import com.example.iotplatform.mqtt.config.MqttProperties;
import com.example.iotplatform.security.LoginUser;
import com.example.iotplatform.telemetry.service.TelemetryService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class MqttAccessServiceTest {

    private static final String DEVICE_ID = "DVC_TEMP_001";

    @Mock
    private DeviceService deviceService;

    @Mock
    private MqttProperties mqttProperties;

    @Mock
    private MqttDeviceSessionService sessionService;

    @Mock
    private TelemetryService telemetryService;

    @Mock
    private DeviceEventService deviceEventService;

    @Mock
    private CommandService commandService;

    @InjectMocks
    private MqttAccessService mqttAccessService;

    @BeforeEach
    void setUp() {
        when(mqttProperties.getAccessHost()).thenReturn("localhost");
        when(mqttProperties.getPort()).thenReturn(1883);
        setAuthentication(new LoginUser(1L, "admin", "admin"));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getAccessInfoBuildsTopicsFromDevice() {
        DeviceDetailResponse device = new DeviceDetailResponse(
                DEVICE_ID,
                "P_TEMP_SENSOR",
                null,
                null,
                null,
                null,
                null,
                "temp-secret-001",
                null,
                null,
                null,
                null,
                null
        );

        when(deviceService.getDevice(DEVICE_ID)).thenReturn(device);

        var response = mqttAccessService.getAccessInfo(DEVICE_ID);

        assertThat(response.getHost()).isEqualTo("localhost");
        assertThat(response.getPort()).isEqualTo(1883);
        assertThat(response.getClientId()).isEqualTo(DEVICE_ID);
        assertThat(response.getPassword()).isEqualTo("temp-secret-001");
        assertThat(response.getTelemetryTopic()).isEqualTo("iot/P_TEMP_SENSOR/DVC_TEMP_001/telemetry");
    }

    @Test
    void getAccessInfoRequiresAdminRole() {
        setAuthentication(new LoginUser(2L, "viewer", "viewer"));

        assertThatThrownBy(() -> mqttAccessService.getAccessInfo(DEVICE_ID))
                .isInstanceOf(BusinessException.class)
                .extracting("errorCode")
                .isEqualTo(ErrorCode.FORBIDDEN);
    }

    private void setAuthentication(LoginUser user) {
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                user,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + user.role()))
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
