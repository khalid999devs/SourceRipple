package io.sourceripple.integration.infrastructure;

import io.sourceripple.identity.infrastructure.security.handler.JsonAccessDeniedHandler;
import io.sourceripple.identity.infrastructure.security.handler.JsonAuthenticationEntryPoint;
import io.sourceripple.integration.application.ApiKeyService;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.context.NullSecurityContextRepository;

/**
 * Stateless chain for {@code Authorization: Bearer sr_...} and {@code /mcp}. Keys only read project data;
 * admin, organizations, members, webhooks, keys and notifications are denied before any controller runs.
 * Registered only when {@code sourceripple.features.api-keys} is true; the MCP tools need it as well.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "sourceripple.features.api-keys", havingValue = "true")
class ApiKeySecurityConfig {

    @Bean
    @Order(3)
    SecurityFilterChain apiKeySecurityFilterChain(HttpSecurity http, ApiKeyService keys,
            JsonAuthenticationEntryPoint authenticationEntryPoint, JsonAccessDeniedHandler accessDeniedHandler)
            throws Exception {
        return http.securityMatcher(ApiKeySecurityConfig::usesApiKey)
                .addFilterBefore(new ApiKeyAuthenticationFilter(keys), AuthorizationFilter.class)
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.FORWARD, DispatcherType.ERROR, DispatcherType.ASYNC).permitAll()
                        .requestMatchers("/mcp", "/mcp/**").authenticated()
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/projects/*",
                                "/api/v1/projects/*/watches",
                                "/api/v1/projects/*/dependencies",
                                "/api/v1/projects/*/changes",
                                "/api/v1/projects/*/impacts",
                                "/api/v1/watches/**",
                                "/api/v1/dependencies/**",
                                "/api/v1/changes/**",
                                "/api/v1/impacts/**").authenticated()
                        .anyRequest().denyAll())
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .securityContext(context -> context.securityContextRepository(new NullSecurityContextRepository()))
                .requestCache(cache -> cache.disable())
                .build();
    }

    private static boolean usesApiKey(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        String path = request.getRequestURI().substring(request.getContextPath().length());
        return (header != null && header.startsWith(ApiKeyAuthenticationFilter.BEARER + "sr_"))
                || path.equals("/mcp") || path.startsWith("/mcp/");
    }
}
