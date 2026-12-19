package com.company.authservice.shared;

import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;

@org.springframework.context.annotation.Configuration(proxyBeanMethods = false)
public class Configuration {
    @Bean
    public Customizer<AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry> authCustomizer() {
        return registry -> {
            registry.requestMatchers(HttpMethod.POST, "/auth").permitAll();
            registry.requestMatchers(HttpMethod.POST, "/auth/refresh").permitAll();
            registry.requestMatchers(HttpMethod.POST, "/auth/passwordless/otp").permitAll();
            registry.requestMatchers(HttpMethod.POST, "/auth/passwordless").permitAll();
            registry.requestMatchers(HttpMethod.GET, "/auth").authenticated();
            registry.requestMatchers(HttpMethod.POST, "/auth/logout").authenticated();
            registry.requestMatchers(HttpMethod.POST, "/users/reset/password/otp").permitAll();
            registry.requestMatchers(HttpMethod.PATCH, "/users/reset/password").permitAll();
            registry.requestMatchers(HttpMethod.PATCH, "/users/update/password").authenticated();
            registry.requestMatchers("/users/**").hasAnyRole("admin", "authservice:users");
        };
    }
}
