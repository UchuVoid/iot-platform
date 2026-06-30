package com.example.iotplatform.command.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.iotplatform.command.dto.CommandSendRequest;
import com.example.iotplatform.command.entity.CommandLog;
import com.example.iotplatform.command.mapper.CommandLogMapper;
import com.example.iotplatform.device.entity.Device;
import com.example.iotplatform.device.mapper.DeviceMapper;
import com.example.iotplatform.product.entity.ThingService;
import com.example.iotplatform.product.mapper.ThingServiceMapper;
import com.example.iotplatform.realtime.service.RealtimeMessageService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CommandServiceTest {

    @Mock
    private DeviceMapper deviceMapper;

    @Mock
    private ThingServiceMapper thingServiceMapper;

    @Mock
    private CommandLogMapper commandLogMapper;

    @Mock
    private MqttCommandPublisher mqttCommandPublisher;

    @Mock
    private RealtimeMessageService realtimeMessageService;

    private CommandService commandService;

    @BeforeEach
    void setUp() {
        commandService = new CommandService(
                deviceMapper,
                thingServiceMapper,
                commandLogMapper,
                mqttCommandPublisher,
                realtimeMessageService,
                new ObjectMapper()
        );
    }

    @Test
    void sendCommandCreatesPendingLogAndPublishesToDeviceTopic() {
        Device device = new Device();
        device.setDeviceId("DVC_LIGHT_001");
        device.setProductId("P_SMART_LIGHT");

        ThingService service = new ThingService();
        service.setIdentifier("setBrightness");
        service.setName("设置亮度");

        when(deviceMapper.selectById("DVC_LIGHT_001")).thenReturn(device);
        when(thingServiceMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(service);
        when(commandLogMapper.insert(any(CommandLog.class))).thenReturn(1);

        CommandSendRequest request = new CommandSendRequest();
        request.setServiceIdentifier("setBrightness");
        request.setParams("{\"brightness\":80}");

        var response = commandService.sendCommand("DVC_LIGHT_001", request);

        assertThat(response.getStatus()).isEqualTo("pending");
        assertThat(response.getCommandId()).startsWith("CMD_");
        assertThat(response.getServiceIdentifier()).isEqualTo("setBrightness");

        ArgumentCaptor<String> topicCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> payloadCaptor = ArgumentCaptor.forClass(String.class);
        verify(mqttCommandPublisher).publish(topicCaptor.capture(), payloadCaptor.capture());

        assertThat(topicCaptor.getValue()).startsWith("iot/P_SMART_LIGHT/DVC_LIGHT_001/command/CMD_");
        assertThat(payloadCaptor.getValue()).contains("setBrightness");
        assertThat(payloadCaptor.getValue()).contains("\"brightness\":80");
    }

    @Test
    void handleResponseUpdatesPendingLogToSuccess() {
        Device device = new Device();
        device.setDeviceId("DVC_LIGHT_001");
        device.setProductId("P_SMART_LIGHT");

        CommandLog commandLog = new CommandLog();
        commandLog.setCommandId("CMD_DEMO_001");
        commandLog.setDeviceId("DVC_LIGHT_001");
        commandLog.setServiceIdentifier("setBrightness");
        commandLog.setCommandName("设置亮度");
        commandLog.setCommandParams("{\"brightness\":80}");
        commandLog.setStatus("pending");
        commandLog.setRequestTime(LocalDateTime.now());

        when(commandLogMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(commandLog);
        when(deviceMapper.selectById("DVC_LIGHT_001")).thenReturn(device);
        when(commandLogMapper.updateById(any(CommandLog.class))).thenReturn(1);

        var response = commandService.handleCommandResponse("P_SMART_LIGHT", "DVC_LIGHT_001", """
                {"commandId":"CMD_DEMO_001","status":"success","result":{"message":"ok"}}
                """);

        assertThat(response.getStatus()).isEqualTo("success");
        assertThat(response.getResult()).contains("ok");
        verify(commandLogMapper).updateById(any(CommandLog.class));
    }
}
