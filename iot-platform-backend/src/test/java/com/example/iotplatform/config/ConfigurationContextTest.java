package com.example.iotplatform.config;

import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import io.swagger.v3.oas.models.OpenAPI;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class ConfigurationContextTest {

    @Autowired
    private OpenAPI openAPI;

    @Autowired
    private MybatisPlusInterceptor mybatisPlusInterceptor;

    @Autowired
    private WebMvcConfigurer corsConfigurer;

    @Test
    void loadsOpenApiMybatisPlusAndCorsBeans() {
        assertThat(openAPI.getInfo().getTitle()).isEqualTo("IoT Platform API");
        assertThat(mybatisPlusInterceptor.getInterceptors()).isNotEmpty();
        assertThat(corsConfigurer).isNotNull();
    }
}
