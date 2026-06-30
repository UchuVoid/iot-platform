package com.example.iotplatform.telemetry.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.iotplatform.common.BusinessException;
import com.example.iotplatform.common.ErrorCode;
import com.example.iotplatform.product.entity.ThingProperty;
import com.example.iotplatform.product.mapper.ThingPropertyMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TelemetryValidationServiceTest {

    @Mock
    private ThingPropertyMapper thingPropertyMapper;

    private TelemetryValidationService validationService;

    @BeforeEach
    void setUp() {
        validationService = new TelemetryValidationService(thingPropertyMapper, new ObjectMapper());
    }

    @Test
    void validatesDoubleAndIntRange() {
        when(thingPropertyMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                property("temperature", "double", "-20", "50"),
                property("humidity", "int", "0", "100")
        ));

        var result = validationService.validate("P_TEMP_SENSOR", """
                {"temperature":31.5,"humidity":66}
                """);

        assertThat(result).containsEntry("temperature", 31.5);
        assertThat(result).containsEntry("humidity", 66);
    }

    @Test
    void rejectsOutOfRangeTelemetry() {
        when(thingPropertyMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                property("temperature", "double", "-20", "50")
        ));

        assertThatThrownBy(() -> validationService.validate("P_TEMP_SENSOR", """
                {"temperature":55.0}
                """))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getErrorCode()).isEqualTo(ErrorCode.BAD_REQUEST);
                    assertThat(businessException.getMessage()).isEqualTo("telemetry property temperature out of range");
                });
    }

    @Test
    void rejectsUnknownProperty() {
        when(thingPropertyMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                property("temperature", "double", "-20", "50")
        ));

        assertThatThrownBy(() -> validationService.validate("P_TEMP_SENSOR", """
                {"unknownField":1}
                """))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getMessage()).isEqualTo("unknown telemetry property unknownField");
                });
    }

    @Test
    void rejectsInvalidJson() {
        assertThatThrownBy(() -> validationService.validate("P_TEMP_SENSOR", "not-json"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getMessage()).isEqualTo("telemetry payload must be valid json object");
                });
    }

    @Test
    void rejectsBooleanTypeMismatch() {
        when(thingPropertyMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(
                property("switch", "boolean", null, null)
        ));

        assertThatThrownBy(() -> validationService.validate("P_SMART_LIGHT", """
                {"switch":"true"}
                """))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getMessage()).isEqualTo("telemetry property switch type mismatch");
                });
    }

    private ThingProperty property(String identifier, String dataType, String min, String max) {
        ThingProperty property = new ThingProperty();
        property.setIdentifier(identifier);
        property.setDataType(dataType);
        property.setMinValue(min);
        property.setMaxValue(max);
        return property;
    }
}
