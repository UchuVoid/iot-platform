package com.example.iotplatform.product.controller;

import com.example.iotplatform.common.GlobalExceptionHandler;
import com.example.iotplatform.product.dto.ProductResponse;
import com.example.iotplatform.product.service.ProductService;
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

import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProductController.class)
@Import({
        SecurityConfig.class,
        JwtTokenProvider.class,
        JwtProperties.class,
        GlobalExceptionHandler.class
})
@ActiveProfiles("test")
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @MockBean
    private ProductService productService;

    @Test
    void listProductsReturnsSuccess() throws Exception {
        when(productService.listProducts()).thenReturn(List.of(
                new ProductResponse("P_TEMP_SENSOR", "温湿度传感器", "sensor", "demo", 2L,
                        LocalDateTime.now(), LocalDateTime.now())
        ));

        mockMvc.perform(get("/api/products")
                        .header("Authorization", bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data[0].id").value("P_TEMP_SENSOR"))
                .andExpect(jsonPath("$.data[0].deviceCount").value(2));
    }

    @Test
    void createProductReturnsBadRequestWhenNameMissing() throws Exception {
        mockMvc.perform(post("/api/products")
                        .header("Authorization", bearerToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"type":"sensor"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(400))
                .andExpect(jsonPath("$.message", containsString("name")));
    }

    @Test
    void getProductReturnsDetail() throws Exception {
        when(productService.getProduct("P_TEMP_SENSOR")).thenReturn(
                new ProductResponse("P_TEMP_SENSOR", "温湿度传感器", "sensor", "demo", 0L,
                        LocalDateTime.now(), LocalDateTime.now())
        );

        mockMvc.perform(get("/api/products/P_TEMP_SENSOR")
                        .header("Authorization", bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.id").value("P_TEMP_SENSOR"))
                .andExpect(jsonPath("$.data.name").value("温湿度传感器"))
                .andExpect(jsonPath("$.data.deviceCount").value(0));
    }

    @Test
    void deleteProductReturnsSuccess() throws Exception {
        mockMvc.perform(delete("/api/products/P_TEMP_SENSOR")
                        .header("Authorization", bearerToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(productService).deleteProduct("P_TEMP_SENSOR");
    }

    @Test
    void listProductsReturnsUnauthorizedWithoutToken() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value(401));
    }

    private String bearerToken() {
        return "Bearer " + jwtTokenProvider.generateToken(1L, "admin", "admin");
    }
}
