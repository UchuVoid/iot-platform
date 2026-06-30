package com.example.iotplatform.product.controller;

import com.example.iotplatform.common.ApiResponse;
import com.example.iotplatform.product.dto.*;
import com.example.iotplatform.product.service.ThingModelService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ThingModelController {

    private final ThingModelService thingModelService;

    public ThingModelController(ThingModelService thingModelService) {
        this.thingModelService = thingModelService;
    }

    @GetMapping("/products/{productId}/thing-model")
    public ApiResponse<ThingModelResponse> getThingModel(@PathVariable String productId) {
        return ApiResponse.success(thingModelService.getThingModel(productId));
    }

    @PostMapping("/products/{productId}/properties")
    public ApiResponse<ThingPropertyResponse> createProperty(@PathVariable String productId,
                                                             @Valid @RequestBody ThingPropertyRequest request) {
        return ApiResponse.success(thingModelService.createProperty(productId, request));
    }

    @PutMapping("/properties/{id}")
    public ApiResponse<ThingPropertyResponse> updateProperty(@PathVariable String id,
                                                             @Valid @RequestBody ThingPropertyRequest request) {
        return ApiResponse.success(thingModelService.updateProperty(id, request));
    }

    @DeleteMapping("/properties/{id}")
    public ApiResponse<Void> deleteProperty(@PathVariable String id) {
        thingModelService.deleteProperty(id);
        return ApiResponse.success();
    }

    @PostMapping("/products/{productId}/services")
    public ApiResponse<ThingServiceResponse> createService(@PathVariable String productId,
                                                           @Valid @RequestBody ThingServiceRequest request) {
        return ApiResponse.success(thingModelService.createService(productId, request));
    }

    @PutMapping("/services/{id}")
    public ApiResponse<ThingServiceResponse> updateService(@PathVariable String id,
                                                           @Valid @RequestBody ThingServiceRequest request) {
        return ApiResponse.success(thingModelService.updateService(id, request));
    }

    @DeleteMapping("/services/{id}")
    public ApiResponse<Void> deleteService(@PathVariable String id) {
        thingModelService.deleteService(id);
        return ApiResponse.success();
    }

    @PostMapping("/products/{productId}/events")
    public ApiResponse<ThingEventResponse> createEvent(@PathVariable String productId,
                                                       @Valid @RequestBody ThingEventRequest request) {
        return ApiResponse.success(thingModelService.createEvent(productId, request));
    }

    @PutMapping("/events/{id}")
    public ApiResponse<ThingEventResponse> updateEvent(@PathVariable String id,
                                                       @Valid @RequestBody ThingEventRequest request) {
        return ApiResponse.success(thingModelService.updateEvent(id, request));
    }

    @DeleteMapping("/events/{id}")
    public ApiResponse<Void> deleteEvent(@PathVariable String id) {
        thingModelService.deleteEvent(id);
        return ApiResponse.success();
    }
}
