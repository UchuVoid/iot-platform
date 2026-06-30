package com.example.iotplatform.alert.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.iotplatform.alert.dto.AlertRecordResponse;
import com.example.iotplatform.alert.entity.AlertRecord;
import com.example.iotplatform.alert.entity.AlertRule;
import com.example.iotplatform.alert.mapper.AlertRecordMapper;
import com.example.iotplatform.alert.mapper.AlertRuleMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class AlertEvaluationService {

    private static final Set<String> NUMERIC_OPERATORS = Set.of(">", ">=", "<", "<=", "==", "!=");
    private static final Set<String> EQUALITY_OPERATORS = Set.of("==", "!=");

    private final AlertRuleMapper alertRuleMapper;
    private final AlertRecordMapper alertRecordMapper;
    private final AlertRecordService alertRecordService;

    public AlertEvaluationService(AlertRuleMapper alertRuleMapper,
                                  AlertRecordMapper alertRecordMapper,
                                  AlertRecordService alertRecordService) {
        this.alertRuleMapper = alertRuleMapper;
        this.alertRecordMapper = alertRecordMapper;
        this.alertRecordService = alertRecordService;
    }

    public List<AlertRecordResponse> evaluate(String deviceId, String productId, Map<String, Object> payload) {
        List<AlertRule> rules = alertRuleMapper.selectList(
                new LambdaQueryWrapper<AlertRule>()
                        .eq(AlertRule::getProductId, productId)
                        .eq(AlertRule::getEnabled, true)
        );

        List<AlertRecordResponse> created = new ArrayList<>();
        for (AlertRule rule : rules) {
            if (!payload.containsKey(rule.getPropertyIdentifier())) {
                continue;
            }

            Object actualValue = payload.get(rule.getPropertyIdentifier());
            if (matches(rule, actualValue)) {
                AlertRecord record = new AlertRecord();
                record.setDeviceId(deviceId);
                record.setProductId(productId);
                record.setRuleId(rule.getId());
                record.setPropertyIdentifier(rule.getPropertyIdentifier());
                record.setActualValue(String.valueOf(actualValue));
                record.setAlertContent(rule.getAlertContent());
                record.setStatus("pending");
                record.setAlertTime(LocalDateTime.now());
                alertRecordMapper.insert(record);
                created.add(alertRecordService.toResponse(record));
            }
        }

        return created;
    }

    private boolean matches(AlertRule rule, Object actualValue) {
        String operator = rule.getOperator();
        String threshold = rule.getThreshold();

        if (actualValue instanceof Number) {
            if (!NUMERIC_OPERATORS.contains(operator)) {
                return false;
            }
            BigDecimal actual = new BigDecimal(actualValue.toString());
            BigDecimal thresholdValue = new BigDecimal(threshold);
            return compareNumeric(actual, thresholdValue, operator);
        }

        if (actualValue instanceof Boolean || actualValue instanceof String) {
            if (!EQUALITY_OPERATORS.contains(operator)) {
                return false;
            }
            String actualText = String.valueOf(actualValue);
            if ("==".equals(operator)) {
                return actualText.equals(threshold);
            }
            return !actualText.equals(threshold);
        }

        return false;
    }

    private boolean compareNumeric(BigDecimal actual, BigDecimal threshold, String operator) {
        int comparison = actual.compareTo(threshold);
        return switch (operator) {
            case ">" -> comparison > 0;
            case ">=" -> comparison >= 0;
            case "<" -> comparison < 0;
            case "<=" -> comparison <= 0;
            case "==" -> comparison == 0;
            case "!=" -> comparison != 0;
            default -> false;
        };
    }
}
