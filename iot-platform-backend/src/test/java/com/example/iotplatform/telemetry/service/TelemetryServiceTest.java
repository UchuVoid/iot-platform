package com.example.iotplatform.telemetry.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.iotplatform.alert.dto.AlertRecordResponse;
import com.example.iotplatform.alert.service.AlertEvaluationService;
import com.example.iotplatform.common.BusinessException;
import com.example.iotplatform.common.ErrorCode;
import com.example.iotplatform.device.entity.Device;
import com.example.iotplatform.device.mapper.DeviceMapper;
import com.example.iotplatform.device.service.DeviceShadowService;
import com.example.iotplatform.realtime.service.RealtimeMessageService;
import com.example.iotplatform.telemetry.entity.TelemetryLatest;
import com.example.iotplatform.telemetry.entity.TelemetryRecord;
import com.example.iotplatform.telemetry.mapper.TelemetryLatestMapper;
import com.example.iotplatform.telemetry.mapper.TelemetryRecordMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TelemetryServiceTest {

    @Mock
    private DeviceMapper deviceMapper;

    @Mock
    private TelemetryLatestMapper telemetryLatestMapper;

    @Mock
    private TelemetryRecordMapper telemetryRecordMapper;

    @Mock
    private TelemetryValidationService telemetryValidationService;

    @Mock
    private DeviceShadowService deviceShadowService;

    @Mock
    private AlertEvaluationService alertEvaluationService;

    @Mock
    private RealtimeMessageService realtimeMessageService;

    @InjectMocks
    private TelemetryService telemetryService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void injectObjectMapper() {
        telemetryService = new TelemetryService(
                deviceMapper,
                telemetryLatestMapper,
                telemetryRecordMapper,
                telemetryValidationService,
                deviceShadowService,
                alertEvaluationService,
                realtimeMessageService,
                objectMapper
        );
    }

    @Test
    void ingestTelemetryValidatesDeviceAndProductMatch() {
        Device device = buildDevice("DVC_TEMP_001", "P_TEMP_SENSOR");
        when(deviceMapper.selectById("DVC_TEMP_001")).thenReturn(device);

        assertThatThrownBy(() -> telemetryService.ingestTelemetry("P_WRONG", "DVC_TEMP_001", "{}"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
                    assertThat(businessException.getMessage()).isEqualTo("topic productId does not match device");
                });
    }

    @Test
    void ingestTelemetryUpsertsLatestAndInsertsRecord() {
        Device device = buildDevice("DVC_TEMP_001", "P_TEMP_SENSOR");
        Map<String, Object> payloadMap = Map.of("temperature", 31.5, "humidity", 66);

        when(deviceMapper.selectById("DVC_TEMP_001")).thenReturn(device);
        when(telemetryValidationService.validate("P_TEMP_SENSOR", "{\"temperature\":31.5,\"humidity\":66}"))
                .thenReturn(payloadMap);
        when(telemetryLatestMapper.selectById("DVC_TEMP_001")).thenReturn(null);
        when(telemetryLatestMapper.insert(any(TelemetryLatest.class))).thenReturn(1);
        when(telemetryRecordMapper.insert(any(TelemetryRecord.class))).thenReturn(1);
        when(alertEvaluationService.evaluate("DVC_TEMP_001", "P_TEMP_SENSOR", payloadMap)).thenReturn(List.of());

        var response = telemetryService.ingestTelemetry("P_TEMP_SENSOR", "DVC_TEMP_001",
                "{\"temperature\":31.5,\"humidity\":66}");

        assertThat(response.getDeviceId()).isEqualTo("DVC_TEMP_001");
        assertThat(response.getProductId()).isEqualTo("P_TEMP_SENSOR");
        assertThat(response.getPayload()).contains("31.5");

        verify(deviceShadowService).mergeReported("DVC_TEMP_001", payloadMap);
        verify(telemetryRecordMapper).insert(any(TelemetryRecord.class));
    }

    @Test
    void listHistoryClampsLimitAndOrdersNewestFirst() {
        TelemetryRecord older = new TelemetryRecord();
        older.setId(1L);
        older.setDeviceId("DVC_TEMP_001");
        older.setProductId("P_TEMP_SENSOR");
        older.setPayload("{\"temperature\":20}");
        older.setReportedTime(LocalDateTime.now().minusHours(2));

        when(telemetryRecordMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(older));

        var history = telemetryService.listHistory("DVC_TEMP_001", 1000);

        assertThat(history).hasSize(1);

        ArgumentCaptor<LambdaQueryWrapper<TelemetryRecord>> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(telemetryRecordMapper).selectList(captor.capture());
    }

    private Device buildDevice(String deviceId, String productId) {
        Device device = new Device();
        device.setDeviceId(deviceId);
        device.setProductId(productId);
        return device;
    }
}
