package com.example.iotplatform.product.controller;

import com.example.iotplatform.common.GlobalExceptionHandler;
import com.example.iotplatform.product.dto.ThingModelResponse;
import com.example.iotplatform.product.dto.ThingPropertyRequest;
import com.example.iotplatform.product.dto.ThingPropertyResponse;
import com.example.iotplatform.product.service.ThingModelService;
import com.example.iotplatform.security.JwtProperties;
import com.example.iotplatform.security.JwtTokenProvider;
import com.example.iotplatform.security.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ThingModelController.class)
@Import({
        SecurityConfig.class,
        JwtTokenProvider.class,
        JwtProperties.class,
        GlobalExceptionHandler.class
})
@ActiveProfiles("test")
class ThingModelControllerTest {

    private static final String PRODUCT_ID = "P_TEMP_SENSOR";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private ThingModelService thingModelService;

    @Test
    void getThingModelReturnsSuccess() throws Exception {
        when(thingModelService.getThingModel(PRODUCT_ID)).thenReturn(
                new ThingModelResponse(PRODUCT_ID, List.of(), List.of(), List.of())
        );

        mockMvc.perform(get("/api/products/{productId}/thing-model", PRODUCT_ID)
                        .header("Authorization", bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.productId").value(PRODUCT_ID));
    }

    @Test
    void createPropertyReturnsSuccess() throws Exception {
        when(thingModelService.createProperty(eq(PRODUCT_ID), any(ThingPropertyRequest.class)))
                .thenReturn(new ThingPropertyResponse(
                        "PROP_TEMP", PRODUCT_ID, "温度", "temperature",
                        "double", "0", "100", "℃", "read"
                ));

        mockMvc.perform(post("/api/products/{productId}/properties", PRODUCT_ID)
                        .header("Authorization", bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "温度",
                                  "identifier": "temperature",
                                  "dataType": "double",
                                  "minValue": "0",
                                  "maxValue": "100",
                                  "unit": "℃",
                                  "accessMode": "read"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.identifier").value("temperature"));
    }

    @Test
    void createPropertyReturnsBadRequestWhenDataTypeInvalid() throws Exception {
        mockMvc.perform(post("/api/products/{productId}/properties", PRODUCT_ID)
                        .header("Authorization", bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "温度",
                                  "identifier": "temperature",
                                  "dataType": "number",
                                  "accessMode": "read"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message", containsString("dataType")));
    }

    @Test
    void createPropertyReturnsBadRequestWhenIdentifierMissing() throws Exception {
        mockMvc.perform(post("/api/products/{productId}/properties", PRODUCT_ID)
                        .header("Authorization", bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "温度",
                                  "dataType": "double",
                                  "accessMode": "read"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message", containsString("identifier")));
    }

    @Test
    void updatePropertyReturnsSuccess() throws Exception {
        when(thingModelService.updateProperty(eq("PROP_TEMP"), any(ThingPropertyRequest.class)))
                .thenReturn(new ThingPropertyResponse(
                        "PROP_TEMP", PRODUCT_ID, "温度", "temperature",
                        "double", "0", "100", "℃", "read"
                ));

        mockMvc.perform(put("/api/properties/PROP_TEMP")
                        .header("Authorization", bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "温度",
                                  "identifier": "temperature",
                                  "dataType": "double",
                                  "accessMode": "read"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.id").value("PROP_TEMP"));
    }

    @Test
    void deletePropertyReturnsSuccess() throws Exception {
        mockMvc.perform(delete("/api/properties/PROP_TEMP")
                        .header("Authorization", bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(thingModelService).deleteProperty("PROP_TEMP");
    }

    private String bearerToken() {
        return "Bearer " + jwtTokenProvider.generateToken(1L, "admin", "admin");
    }
}
