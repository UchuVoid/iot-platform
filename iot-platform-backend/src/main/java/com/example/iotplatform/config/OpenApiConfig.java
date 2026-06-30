package com.example.iotplatform.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI iotPlatformOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("IoT Platform API")
                        .description("APIs for the IoT device access and management platform")
                        .version("1.0.0"));
    }
}
