package com.tainted.counseling.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI counselingOpenApi() {
        return new OpenAPI().info(new Info()
                .title("counseling-service API")
                .version("0.1.0")
                .description("AI 상담사 4페르소나 1:1 챗 서비스 (결정론적 LLM mock)"));
    }
}
