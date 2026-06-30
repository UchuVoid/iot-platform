package com.example.iotplatform.alert.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.iotplatform.alert.entity.AlertRecord;
import com.example.iotplatform.alert.entity.AlertRule;
import com.example.iotplatform.alert.mapper.AlertRecordMapper;
import com.example.iotplatform.alert.mapper.AlertRuleMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlertEvaluationServiceTest {

    @Mock
    private AlertRuleMapper alertRuleMapper;

    @Mock
    private AlertRecordMapper alertRecordMapper;

    @Mock
    private AlertRecordService alertRecordService;

    private AlertEvaluationService alertEvaluationService;

    @BeforeEach
    void setUp() {
        alertEvaluationService = new AlertEvaluationService(
                alertRuleMapper, alertRecordMapper, alertRecordService
        );
    }

    @Test
    void createsPendingAlertWhenRuleMatches() {
        AlertRule rule = buildRule("RULE_HIGH_TEMP", "temperature", ">", "30", true);
        when(alertRuleMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(rule));
        when(alertRecordMapper.insert(any(AlertRecord.class))).thenReturn(1);
        when(alertRecordService.toResponse(any(AlertRecord.class))).thenAnswer(invocation -> {
            AlertRecord record = invocation.getArgument(0);
            return new com.example.iotplatform.alert.dto.AlertRecordResponse(
                    1L, "DVC_TEMP_001", "P_TEMP_SENSOR", rule.getId(),
                    record.getPropertyIdentifier(), record.getActualValue(),
                    record.getAlertContent(), record.getStatus(),
                    record.getAlertTime(), null, null
            );
        });

        var alerts = alertEvaluationService.evaluate("DVC_TEMP_001", "P_TEMP_SENSOR",
                Map.of("temperature", 31.5));

        assertThat(alerts).hasSize(1);
        assertThat(alerts.get(0).getStatus()).isEqualTo("pending");

        ArgumentCaptor<AlertRecord> captor = ArgumentCaptor.forClass(AlertRecord.class);
        verify(alertRecordMapper).insert(captor.capture());
        assertThat(captor.getValue().getActualValue()).isEqualTo("31.5");
    }

    @Test
    void skipsAlertWhenRuleDoesNotMatch() {
        AlertRule rule = buildRule("RULE_HIGH_TEMP", "temperature", ">", "30", true);
        when(alertRuleMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(rule));

        var alerts = alertEvaluationService.evaluate("DVC_TEMP_001", "P_TEMP_SENSOR",
                Map.of("temperature", 29));

        assertThat(alerts).isEmpty();
    }

    @Test
    void skipsDisabledRules() {
        AlertRule rule = buildRule("RULE_HIGH_TEMP", "temperature", ">", "30", false);
        when(alertRuleMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());

        var alerts = alertEvaluationService.evaluate("DVC_TEMP_001", "P_TEMP_SENSOR",
                Map.of("temperature", 31.5));

        assertThat(alerts).isEmpty();
    }

    private AlertRule buildRule(String id, String property, String operator, String threshold, boolean enabled) {
        AlertRule rule = new AlertRule();
        rule.setId(id);
        rule.setProductId("P_TEMP_SENSOR");
        rule.setPropertyIdentifier(property);
        rule.setOperator(operator);
        rule.setThreshold(threshold);
        rule.setAlertContent("高温告警");
        rule.setEnabled(enabled);
        return rule;
    }
}
