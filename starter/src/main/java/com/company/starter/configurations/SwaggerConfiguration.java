package com.company.starter.configurations;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Configuration(proxyBeanMethods = false)
public class SwaggerConfiguration {
    @Bean
    public OpenAPI openapi() {
        final var scheme = new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT");
        final var components = new Components().addSecuritySchemes("JWT", scheme);
        final var requirement = new SecurityRequirement().addList("JWT");
        return new OpenAPI().components(components).addSecurityItem(requirement);
    }

    @Bean
    public OperationCustomizer operationCustomizer() {
        return (operation, method) -> {
            final var mapping = AnnotatedElementUtils.findMergedAnnotation(method.getBeanType(), RequestMapping.class);
            if (mapping == null) return operation;
            final var tag = StringUtils.capitalize(mapping.path()[0].replace("/", ""));
            final var summary = StringUtils.capitalize(method.getMethod().getName().replaceAll("([A-Z])", " $1"));
            return operation.summary(summary).tags(List.of(tag));
        };
    }
}
