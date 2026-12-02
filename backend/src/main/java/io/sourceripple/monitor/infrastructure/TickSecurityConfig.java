package io.sourceripple.monitor.infrastructure;

import io.sourceripple.identity.infrastructure.security.handler.JsonAuthenticationEntryPoint;
import io.sourceripple.shared.infrastructure.config.SourceRippleProperties;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.NullSecurityContextRepository;

@Configuration(proxyBeanMethods = false)
class TickSecurityConfig {

    static final String HEADER = "X-SR-Tick-Token";

    @Bean
    @Order(2)
    SecurityFilterChain tickSecurityFilterChain(HttpSecurity http, SourceRippleProperties properties,
            JsonAuthenticationEntryPoint authenticationEntryPoint) throws Exception {
        String secret = properties.tickToken();
        byte[] expected = secret == null || secret.isBlank() ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);

        return http.securityMatcher("/internal/scheduler/tick")
                .authorizeHttpRequests(auth -> auth.anyRequest().access((principal, context) ->
                        new AuthorizationDecision(matches(context.getRequest(), expected))))
                .exceptionHandling(errors -> errors.authenticationEntryPoint(authenticationEntryPoint))
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .securityContext(context -> context.securityContextRepository(new NullSecurityContextRepository()))
                .requestCache(cache -> cache.disable())
                .build();
    }

    private static boolean matches(HttpServletRequest request, byte[] expected) {
        var values = request.getHeaders(HEADER);
        if (expected.length == 0 || !values.hasMoreElements()) {
            return false;
        }
        byte[] supplied = values.nextElement().getBytes(StandardCharsets.UTF_8);
        return !values.hasMoreElements() && MessageDigest.isEqual(expected, supplied);
    }
}
