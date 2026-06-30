package com.example.iotplatform.alert.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.iotplatform.alert.dto.AlertRuleRequest;
import com.example.iotplatform.alert.dto.AlertRuleResponse;
import com.example.iotplatform.alert.entity.AlertRule;
import com.example.iotplatform.alert.mapper.AlertRuleMapper;
import com.example.iotplatform.common.BusinessException;
import com.example.iotplatform.common.ErrorCode;
import com.example.iotplatform.product.entity.Product;
import com.example.iotplatform.product.entity.ThingProperty;
import com.example.iotplatform.product.mapper.ProductMapper;
import com.example.iotplatform.product.mapper.ThingPropertyMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class AlertRuleService {

    private static final Set<String> SUPPORTED_OPERATORS = Set.of(">", ">=", "<", "<=", "==", "!=");

    private final AlertRuleMapper alertRuleMapper;
    private final ProductMapper productMapper;
    private final ThingPropertyMapper thingPropertyMapper;

    public AlertRuleService(AlertRuleMapper alertRuleMapper,
                            ProductMapper productMapper,
                            ThingPropertyMapper thingPropertyMapper) {
        this.alertRuleMapper = alertRuleMapper;
        this.productMapper = productMapper;
        this.thingPropertyMapper = thingPropertyMapper;
    }

    public List<AlertRuleResponse> listRules() {
        return alertRuleMapper.selectList(
                new LambdaQueryWrapper<AlertRule>().orderByDesc(AlertRule::getCreatedTime)
        ).stream().map(this::toResponse).toList();
    }

    public AlertRuleResponse createRule(AlertRuleRequest request) {
        validateRuleRequest(request);

        LocalDateTime now = LocalDateTime.now();
        AlertRule rule = new AlertRule();
        rule.setId("RULE_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase());
        rule.setProductId(request.getProductId());
        rule.setPropertyIdentifier(request.getPropertyIdentifier());
        rule.setOperator(request.getOperator());
        rule.setThreshold(request.getThreshold());
        rule.setAlertContent(request.getAlertContent());
        rule.setEnabled(request.getEnabled() != null ? request.getEnabled() : true);
        rule.setCreatedTime(now);
        rule.setUpdatedTime(now);

        alertRuleMapper.insert(rule);
        return toResponse(rule);
    }

    public AlertRuleResponse updateRule(String id, AlertRuleRequest request) {
        AlertRule rule = alertRuleMapper.selectById(id);
        if (rule == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "alert rule not found");
        }

        validateRuleRequest(request);

        rule.setProductId(request.getProductId());
        rule.setPropertyIdentifier(request.getPropertyIdentifier());
        rule.setOperator(request.getOperator());
        rule.setThreshold(request.getThreshold());
        rule.setAlertContent(request.getAlertContent());
        rule.setEnabled(request.getEnabled() != null ? request.getEnabled() : true);
        rule.setUpdatedTime(LocalDateTime.now());

        alertRuleMapper.updateById(rule);
        return toResponse(rule);
    }

    public void deleteRule(String id) {
        AlertRule rule = alertRuleMapper.selectById(id);
        if (rule == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "alert rule not found");
        }
        alertRuleMapper.deleteById(id);
    }

    public AlertRuleResponse getRule(String id) {
        AlertRule rule = alertRuleMapper.selectById(id);
        if (rule == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "alert rule not found");
        }
        return toResponse(rule);
    }

    private void validateRuleRequest(AlertRuleRequest request) {
        Product product = productMapper.selectById(request.getProductId());
        if (product == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "product not found");
        }

        if (!SUPPORTED_OPERATORS.contains(request.getOperator())) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "unsupported alert operator");
        }

        Long propertyCount = thingPropertyMapper.selectCount(
                new LambdaQueryWrapper<ThingProperty>()
                        .eq(ThingProperty::getProductId, request.getProductId())
                        .eq(ThingProperty::getIdentifier, request.getPropertyIdentifier())
        );
        if (propertyCount == null || propertyCount == 0) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "property identifier not found");
        }
    }

    private AlertRuleResponse toResponse(AlertRule rule) {
        return new AlertRuleResponse(
                rule.getId(),
                rule.getProductId(),
                rule.getPropertyIdentifier(),
                rule.getOperator(),
                rule.getThreshold(),
                rule.getAlertContent(),
                rule.getEnabled(),
                rule.getCreatedTime(),
                rule.getUpdatedTime()
        );
    }
}
