package com.example.iotplatform.alert.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.iotplatform.alert.dto.AlertRuleRequest;
import com.example.iotplatform.alert.entity.AlertRule;
import com.example.iotplatform.alert.mapper.AlertRuleMapper;
import com.example.iotplatform.common.BusinessException;
import com.example.iotplatform.common.ErrorCode;
import com.example.iotplatform.product.entity.Product;
import com.example.iotplatform.product.mapper.ProductMapper;
import com.example.iotplatform.product.mapper.ThingPropertyMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlertRuleServiceTest {

    @Mock
    private AlertRuleMapper alertRuleMapper;

    @Mock
    private ProductMapper productMapper;

    @Mock
    private ThingPropertyMapper thingPropertyMapper;

    @InjectMocks
    private AlertRuleService alertRuleService;

    @Test
    void createRuleThrowsWhenProductMissing() {
        AlertRuleRequest request = buildRequest();
        when(productMapper.selectById("P_TEMP_SENSOR")).thenReturn(null);

        assertThatThrownBy(() -> alertRuleService.createRule(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getMessage()).isEqualTo("product not found");
                });
    }

    @Test
    void createRuleThrowsWhenOperatorUnsupported() {
        AlertRuleRequest request = buildRequest();
        request.setOperator("??");

        when(productMapper.selectById("P_TEMP_SENSOR")).thenReturn(buildProduct());

        assertThatThrownBy(() -> alertRuleService.createRule(request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getMessage()).isEqualTo("unsupported alert operator");
                });
    }

    @Test
    void createRuleGeneratesIdAndPersists() {
        AlertRuleRequest request = buildRequest();
        when(productMapper.selectById("P_TEMP_SENSOR")).thenReturn(buildProduct());
        when(thingPropertyMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);
        when(alertRuleMapper.insert(any(AlertRule.class))).thenReturn(1);

        var response = alertRuleService.createRule(request);

        assertThat(response.getId()).startsWith("RULE_");
        assertThat(response.getPropertyIdentifier()).isEqualTo("temperature");
    }

    @Test
    void deleteRulePhysicallyRemovesRule() {
        AlertRule rule = new AlertRule();
        rule.setId("RULE_HIGH_TEMP");
        when(alertRuleMapper.selectById("RULE_HIGH_TEMP")).thenReturn(rule);

        alertRuleService.deleteRule("RULE_HIGH_TEMP");

        verify(alertRuleMapper).deleteById("RULE_HIGH_TEMP");
    }

    private AlertRuleRequest buildRequest() {
        AlertRuleRequest request = new AlertRuleRequest();
        request.setProductId("P_TEMP_SENSOR");
        request.setPropertyIdentifier("temperature");
        request.setOperator(">");
        request.setThreshold("30");
        request.setAlertContent("高温告警");
        request.setEnabled(true);
        return request;
    }

    private Product buildProduct() {
        Product product = new Product();
        product.setId("P_TEMP_SENSOR");
        product.setName("温湿度传感器");
        return product;
    }
}
