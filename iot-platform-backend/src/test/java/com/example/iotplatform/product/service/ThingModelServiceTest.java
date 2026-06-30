package com.example.iotplatform.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.iotplatform.common.BusinessException;
import com.example.iotplatform.common.ErrorCode;
import com.example.iotplatform.product.dto.*;
import com.example.iotplatform.product.entity.Product;
import com.example.iotplatform.product.entity.ThingEvent;
import com.example.iotplatform.product.entity.ThingProperty;
import com.example.iotplatform.product.entity.ThingService;
import com.example.iotplatform.product.mapper.ProductMapper;
import com.example.iotplatform.product.mapper.ThingEventMapper;
import com.example.iotplatform.product.mapper.ThingPropertyMapper;
import com.example.iotplatform.product.mapper.ThingServiceMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ThingModelServiceTest {

    private static final String PRODUCT_ID = "P_TEMP_SENSOR";

    @Mock
    private ProductMapper productMapper;

    @Mock
    private ThingPropertyMapper propertyMapper;

    @Mock
    private ThingServiceMapper serviceMapper;

    @Mock
    private ThingEventMapper eventMapper;

    @InjectMocks
    private ThingModelService thingModelService;

    private Product product;

    @BeforeEach
    void setUp() {
        product = new Product();
        product.setId(PRODUCT_ID);
        product.setName("温湿度传感器");
        product.setType("sensor");
    }

    @Test
    void getThingModelReturnsPropertiesServicesAndEvents() {
        ThingProperty property = new ThingProperty();
        property.setId("PROP_TEMP");
        property.setProductId(PRODUCT_ID);
        property.setName("温度");
        property.setIdentifier("temperature");
        property.setDataType("double");
        property.setAccessMode("read");

        ThingService service = new ThingService();
        service.setId("SVC_SWITCH");
        service.setProductId(PRODUCT_ID);
        service.setName("开关");
        service.setIdentifier("switch");

        ThingEvent event = new ThingEvent();
        event.setId("EVT_ALARM");
        event.setProductId(PRODUCT_ID);
        event.setName("高温告警");
        event.setIdentifier("high_temp");
        event.setEventType("warn");

        when(productMapper.selectById(PRODUCT_ID)).thenReturn(product);
        when(propertyMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(property));
        when(serviceMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(service));
        when(eventMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(event));

        ThingModelResponse response = thingModelService.getThingModel(PRODUCT_ID);

        assertThat(response.getProductId()).isEqualTo(PRODUCT_ID);
        assertThat(response.getProperties()).hasSize(1);
        assertThat(response.getServices()).hasSize(1);
        assertThat(response.getEvents()).hasSize(1);
        assertThat(response.getProperties().get(0).getIdentifier()).isEqualTo("temperature");
    }

    @Test
    void createPropertyThrowsConflictWhenIdentifierDuplicate() {
        ThingPropertyRequest request = buildPropertyRequest("temperature");

        when(productMapper.selectById(PRODUCT_ID)).thenReturn(product);
        when(propertyMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        assertThatThrownBy(() -> thingModelService.createProperty(PRODUCT_ID, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getErrorCode()).isEqualTo(ErrorCode.CONFLICT);
                    assertThat(businessException.getMessage()).isEqualTo("property identifier already exists");
                });
    }

    @Test
    void createServiceThrowsConflictWhenIdentifierDuplicate() {
        ThingServiceRequest request = buildServiceRequest("switch");

        when(productMapper.selectById(PRODUCT_ID)).thenReturn(product);
        when(serviceMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        assertThatThrownBy(() -> thingModelService.createService(PRODUCT_ID, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getErrorCode()).isEqualTo(ErrorCode.CONFLICT);
                    assertThat(businessException.getMessage()).isEqualTo("service identifier already exists");
                });
    }

    @Test
    void createEventThrowsConflictWhenIdentifierDuplicate() {
        ThingEventRequest request = buildEventRequest("high_temp");

        when(productMapper.selectById(PRODUCT_ID)).thenReturn(product);
        when(eventMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        assertThatThrownBy(() -> thingModelService.createEvent(PRODUCT_ID, request))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getErrorCode()).isEqualTo(ErrorCode.CONFLICT);
                    assertThat(businessException.getMessage()).isEqualTo("event identifier already exists");
                });
    }

    @Test
    void updatePropertyThrowsNotFoundWhenMissing() {
        when(propertyMapper.selectById("missing")).thenReturn(null);

        assertThatThrownBy(() -> thingModelService.updateProperty("missing", buildPropertyRequest("temperature")))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                    assertThat(businessException.getMessage()).isEqualTo("property not found");
                });
    }

    @Test
    void deleteServiceThrowsNotFoundWhenMissing() {
        when(serviceMapper.selectById("missing")).thenReturn(null);

        assertThatThrownBy(() -> thingModelService.deleteService("missing"))
                .isInstanceOf(BusinessException.class)
                .satisfies(ex -> {
                    BusinessException businessException = (BusinessException) ex;
                    assertThat(businessException.getErrorCode()).isEqualTo(ErrorCode.NOT_FOUND);
                    assertThat(businessException.getMessage()).isEqualTo("service not found");
                });
    }

    private ThingPropertyRequest buildPropertyRequest(String identifier) {
        ThingPropertyRequest request = new ThingPropertyRequest();
        request.setName("温度");
        request.setIdentifier(identifier);
        request.setDataType("double");
        request.setAccessMode("read");
        return request;
    }

    private ThingServiceRequest buildServiceRequest(String identifier) {
        ThingServiceRequest request = new ThingServiceRequest();
        request.setName("开关");
        request.setIdentifier(identifier);
        return request;
    }

    private ThingEventRequest buildEventRequest(String identifier) {
        ThingEventRequest request = new ThingEventRequest();
        request.setName("高温告警");
        request.setIdentifier(identifier);
        request.setEventType("warn");
        return request;
    }
}
