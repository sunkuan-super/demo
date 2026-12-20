package com.practice.sk.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(info = @Info(title = "招行重构项目——数据报表模块构建RESTful API",
        description = "招行重构-数据报表", version = "1.0"))
public class SwaggerConfig {
    @Bean
    public GroupedOpenApi createRestApi4() {
        return GroupedOpenApi.builder().group("reports").displayName("前端--报表统计--接口")
                .packagesToScan("com.practice.sk.controller").build();
    }
}
