package com.example.iotplatform.product.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.toolkit.support.SFunction;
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
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class ThingModelService {

    private final ProductMapper productMapper;
    private final ThingPropertyMapper propertyMapper;
    private final ThingServiceMapper serviceMapper;
    private final ThingEventMapper eventMapper;

    public ThingModelService(ProductMapper productMapper,
                             ThingPropertyMapper propertyMapper,
                             ThingServiceMapper serviceMapper,
                             ThingEventMapper eventMapper) {
        this.productMapper = productMapper;
        this.propertyMapper = propertyMapper;
        this.serviceMapper = serviceMapper;
        this.eventMapper = eventMapper;
    }

    public ThingModelResponse getThingModel(String productId) {
        requireProduct(productId);

        return new ThingModelResponse(
                productId,
                propertyMapper.selectList(new LambdaQueryWrapper<ThingProperty>().eq(ThingProperty::getProductId, productId))
                        .stream().map(this::toPropertyResponse).toList(),
                serviceMapper.selectList(new LambdaQueryWrapper<ThingService>().eq(ThingService::getProductId, productId))
                        .stream().map(this::toServiceResponse).toList(),
                eventMapper.selectList(new LambdaQueryWrapper<ThingEvent>().eq(ThingEvent::getProductId, productId))
                        .stream().map(this::toEventResponse).toList()
        );
    }

    public ThingPropertyResponse createProperty(String productId, ThingPropertyRequest request) {
        requireProduct(productId);
        ensureIdentifierUnique(
                propertyMapper,
                ThingProperty::getProductId,
                ThingProperty::getIdentifier,
                ThingProperty::getId,
                productId,
                request.getIdentifier(),
                null,
                "property identifier already exists"
        );

        LocalDateTime now = LocalDateTime.now();

        ThingProperty property = new ThingProperty();
        property.setId("PROP_" + shortId());
        property.setProductId(productId);
        property.setName(request.getName());
        property.setIdentifier(request.getIdentifier());
        property.setDataType(request.getDataType());
        property.setMinValue(request.getMinValue());
        property.setMaxValue(request.getMaxValue());
        property.setUnit(request.getUnit());
        property.setAccessMode(request.getAccessMode());
        property.setCreatedTime(now);
        property.setUpdatedTime(now);

        propertyMapper.insert(property);
        return toPropertyResponse(property);
    }

    public ThingPropertyResponse updateProperty(String id, ThingPropertyRequest request) {
        ThingProperty property = propertyMapper.selectById(id);
        if (property == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "property not found");
        }

        ensureIdentifierUnique(
                propertyMapper,
                ThingProperty::getProductId,
                ThingProperty::getIdentifier,
                ThingProperty::getId,
                property.getProductId(),
                request.getIdentifier(),
                id,
                "property identifier already exists"
        );

        property.setName(request.getName());
        property.setIdentifier(request.getIdentifier());
        property.setDataType(request.getDataType());
        property.setMinValue(request.getMinValue());
        property.setMaxValue(request.getMaxValue());
        property.setUnit(request.getUnit());
        property.setAccessMode(request.getAccessMode());
        property.setUpdatedTime(LocalDateTime.now());

        propertyMapper.updateById(property);
        return toPropertyResponse(property);
    }

    /**
     * Known limitation: does not check whether the property is referenced by device shadow data.
     */
    public void deleteProperty(String id) {
        if (propertyMapper.selectById(id) == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "property not found");
        }
        propertyMapper.deleteById(id);
    }

    public ThingServiceResponse createService(String productId, ThingServiceRequest request) {
        requireProduct(productId);
        ensureIdentifierUnique(
                serviceMapper,
                ThingService::getProductId,
                ThingService::getIdentifier,
                ThingService::getId,
                productId,
                request.getIdentifier(),
                null,
                "service identifier already exists"
        );

        LocalDateTime now = LocalDateTime.now();

        ThingService service = new ThingService();
        service.setId("SVC_" + shortId());
        service.setProductId(productId);
        service.setName(request.getName());
        service.setIdentifier(request.getIdentifier());
        service.setInputParams(request.getInputParams());
        service.setOutputParams(request.getOutputParams());
        service.setDescription(request.getDescription());
        service.setCreatedTime(now);
        service.setUpdatedTime(now);

        serviceMapper.insert(service);
        return toServiceResponse(service);
    }

    public ThingServiceResponse updateService(String id, ThingServiceRequest request) {
        ThingService service = serviceMapper.selectById(id);
        if (service == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "service not found");
        }

        ensureIdentifierUnique(
                serviceMapper,
                ThingService::getProductId,
                ThingService::getIdentifier,
                ThingService::getId,
                service.getProductId(),
                request.getIdentifier(),
                id,
                "service identifier already exists"
        );

        service.setName(request.getName());
        service.setIdentifier(request.getIdentifier());
        service.setInputParams(request.getInputParams());
        service.setOutputParams(request.getOutputParams());
        service.setDescription(request.getDescription());
        service.setUpdatedTime(LocalDateTime.now());

        serviceMapper.updateById(service);
        return toServiceResponse(service);
    }

    /**
     * Known limitation: does not check whether pending commands reference this service.
     */
    public void deleteService(String id) {
        if (serviceMapper.selectById(id) == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "service not found");
        }
        serviceMapper.deleteById(id);
    }

    public ThingEventResponse createEvent(String productId, ThingEventRequest request) {
        requireProduct(productId);
        ensureIdentifierUnique(
                eventMapper,
                ThingEvent::getProductId,
                ThingEvent::getIdentifier,
                ThingEvent::getId,
                productId,
                request.getIdentifier(),
                null,
                "event identifier already exists"
        );

        LocalDateTime now = LocalDateTime.now();

        ThingEvent event = new ThingEvent();
        event.setId("EVT_" + shortId());
        event.setProductId(productId);
        event.setName(request.getName());
        event.setIdentifier(request.getIdentifier());
        event.setEventType(request.getEventType());
        event.setDescription(request.getDescription());
        event.setCreatedTime(now);
        event.setUpdatedTime(now);

        eventMapper.insert(event);
        return toEventResponse(event);
    }

    public ThingEventResponse updateEvent(String id, ThingEventRequest request) {
        ThingEvent event = eventMapper.selectById(id);
        if (event == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "event not found");
        }

        ensureIdentifierUnique(
                eventMapper,
                ThingEvent::getProductId,
                ThingEvent::getIdentifier,
                ThingEvent::getId,
                event.getProductId(),
                request.getIdentifier(),
                id,
                "event identifier already exists"
        );

        event.setName(request.getName());
        event.setIdentifier(request.getIdentifier());
        event.setEventType(request.getEventType());
        event.setDescription(request.getDescription());
        event.setUpdatedTime(LocalDateTime.now());

        eventMapper.updateById(event);
        return toEventResponse(event);
    }

    public void deleteEvent(String id) {
        if (eventMapper.selectById(id) == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "event not found");
        }
        eventMapper.deleteById(id);
    }

    private void requireProduct(String productId) {
        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "product not found");
        }
    }

    private <T> void ensureIdentifierUnique(BaseMapper<T> mapper,
                                          SFunction<T, String> productIdColumn,
                                          SFunction<T, String> identifierColumn,
                                          SFunction<T, String> idColumn,
                                          String productId,
                                          String identifier,
                                          String currentId,
                                          String conflictMessage) {
        Long count = mapper.selectCount(new LambdaQueryWrapper<T>()
                .eq(productIdColumn, productId)
                .eq(identifierColumn, identifier)
                .ne(currentId != null, idColumn, currentId));
        if (count > 0) {
            throw new BusinessException(ErrorCode.CONFLICT, conflictMessage);
        }
    }

    private String shortId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }

    private ThingPropertyResponse toPropertyResponse(ThingProperty property) {
        return new ThingPropertyResponse(
                property.getId(),
                property.getProductId(),
                property.getName(),
                property.getIdentifier(),
                property.getDataType(),
                property.getMinValue(),
                property.getMaxValue(),
                property.getUnit(),
                property.getAccessMode()
        );
    }

    private ThingServiceResponse toServiceResponse(ThingService service) {
        return new ThingServiceResponse(
                service.getId(),
                service.getProductId(),
                service.getName(),
                service.getIdentifier(),
                service.getInputParams(),
                service.getOutputParams(),
                service.getDescription()
        );
    }

    private ThingEventResponse toEventResponse(ThingEvent event) {
        return new ThingEventResponse(
                event.getId(),
                event.getProductId(),
                event.getName(),
                event.getIdentifier(),
                event.getEventType(),
                event.getDescription()
        );
    }
}
