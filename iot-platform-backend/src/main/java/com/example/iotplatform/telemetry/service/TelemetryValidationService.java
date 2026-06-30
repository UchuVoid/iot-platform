package com.example.iotplatform.telemetry.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.iotplatform.common.BusinessException;
import com.example.iotplatform.common.ErrorCode;
import com.example.iotplatform.product.entity.ThingProperty;
import com.example.iotplatform.product.mapper.ThingPropertyMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class TelemetryValidationService {

    private final ThingPropertyMapper thingPropertyMapper;
    private final ObjectMapper objectMapper;

    public TelemetryValidationService(ThingPropertyMapper thingPropertyMapper, ObjectMapper objectMapper) {
        this.thingPropertyMapper = thingPropertyMapper;
        this.objectMapper = objectMapper;
    }

    public Map<String, Object> validate(String productId, String payloadJson) {
        Map<String, Object> payload;
        try {
            payload = objectMapper.readValue(payloadJson, new TypeReference<Map<String, Object>>() {});
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "telemetry payload must be valid json object");
        }

        if (payload == null || payload.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "telemetry payload must be valid json object");
        }

        List<ThingProperty> properties = thingPropertyMapper.selectList(
                new LambdaQueryWrapper<ThingProperty>().eq(ThingProperty::getProductId, productId)
        );

        Map<String, ThingProperty> propertyByIdentifier = new LinkedHashMap<>();
        for (ThingProperty property : properties) {
            propertyByIdentifier.put(property.getIdentifier(), property);
        }

        Map<String, Object> normalized = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : payload.entrySet()) {
            String key = entry.getKey();
            ThingProperty property = propertyByIdentifier.get(key);
            if (property == null) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "unknown telemetry property " + key);
            }

            Object value = entry.getValue();
            Object normalizedValue = validateAndNormalizeValue(key, property, value);
            normalized.put(key, normalizedValue);
        }

        return normalized;
    }

    private Object validateAndNormalizeValue(String key, ThingProperty property, Object value) {
        String dataType = property.getDataType();
        return switch (dataType) {
            case "int" -> validateInt(key, property, value);
            case "double" -> validateDouble(key, property, value);
            case "boolean" -> validateBoolean(key, value);
            case "string" -> validateString(key, value);
            default -> throw new BusinessException(ErrorCode.BAD_REQUEST,
                    "telemetry property " + key + " type mismatch");
        };
    }

    private Integer validateInt(String key, ThingProperty property, Object value) {
        Integer intValue;
        if (value instanceof Integer i) {
            intValue = i;
        } else if (value instanceof Number number) {
            intValue = number.intValue();
        } else {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "telemetry property " + key + " type mismatch");
        }
        validateRange(key, property, BigDecimal.valueOf(intValue));
        return intValue;
    }

    private Double validateDouble(String key, ThingProperty property, Object value) {
        Double doubleValue;
        if (value instanceof Double d) {
            doubleValue = d;
        } else if (value instanceof Number number) {
            doubleValue = number.doubleValue();
        } else {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "telemetry property " + key + " type mismatch");
        }
        validateRange(key, property, BigDecimal.valueOf(doubleValue));
        return doubleValue;
    }

    private Boolean validateBoolean(String key, Object value) {
        if (value instanceof Boolean b) {
            return b;
        }
        throw new BusinessException(ErrorCode.BAD_REQUEST, "telemetry property " + key + " type mismatch");
    }

    private String validateString(String key, Object value) {
        if (value instanceof String s) {
            return s;
        }
        throw new BusinessException(ErrorCode.BAD_REQUEST, "telemetry property " + key + " type mismatch");
    }

    private void validateRange(String key, ThingProperty property, BigDecimal actual) {
        if (property.getMinValue() != null && !property.getMinValue().isBlank()) {
            BigDecimal min = new BigDecimal(property.getMinValue());
            if (actual.compareTo(min) < 0) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "telemetry property " + key + " out of range");
            }
        }
        if (property.getMaxValue() != null && !property.getMaxValue().isBlank()) {
            BigDecimal max = new BigDecimal(property.getMaxValue());
            if (actual.compareTo(max) > 0) {
                throw new BusinessException(ErrorCode.BAD_REQUEST, "telemetry property " + key + " out of range");
            }
        }
    }
}
