package com.hrm.api.shared.security;

import tools.jackson.databind.ObjectMapper;
import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shared.tenancy.TenantResolutionFilter;
import com.hrm.api.shared.web.CorrelationIdFilter;
import com.hrm.api.shared.web.ProblemDetails;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Stateless JWT security. Filter order: CorrelationId -> JWT authentication -> tenant resolution.
 * CSRF is disabled because the API only accepts bearer tokens (the Next.js BFF holds the cookies).
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private static final String[] PUBLIC_ENDPOINTS = {
        "/api/v1/auth/login",
        "/api/v1/auth/refresh",
        // Device pushes authenticate with a per-device HMAC signature, checked in the service.
        "/api/v1/biometrics/devices/*/punches",
        "/actuator/health/**",
        "/actuator/info",
        "/swagger",
        "/swagger-ui/**",
        "/v3/api-docs/**"
    };

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(HrmProperties properties) {
        CorsConfiguration cfg = new CorsConfiguration();
        cfg.setAllowedOrigins(properties.cors().allowedOrigins());
        cfg.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        cfg.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", CorrelationIdFilter.HEADER_NAME,
            TenantResolutionFilter.TENANT_HEADER));
        cfg.setExposedHeaders(List.of(CorrelationIdFilter.HEADER_NAME, "Location", "Content-Disposition"));
        cfg.setAllowCredentials(false);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cfg);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
        HttpSecurity http,
        CorrelationIdFilter correlationIdFilter,
        JwtAuthenticationFilter jwtFilter,
        PublicEndpointRateLimitFilter publicRateLimitFilter,
        UserRateLimitFilter userRateLimitFilter,
        TenantResolutionFilter tenantFilter,
        CorsConfigurationSource corsConfigurationSource,
        ObjectMapper objectMapper
    ) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(cors -> cors.configurationSource(corsConfigurationSource))
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(eh -> eh
                .authenticationEntryPoint(problemEntryPoint(objectMapper))
                .accessDeniedHandler(problemAccessDeniedHandler(objectMapper)))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(PUBLIC_ENDPOINTS).permitAll()
                .anyRequest().authenticated())
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(correlationIdFilter, JwtAuthenticationFilter.class)
            .addFilterAfter(publicRateLimitFilter, CorrelationIdFilter.class)
            .addFilterAfter(userRateLimitFilter, JwtAuthenticationFilter.class)
            .addFilterAfter(tenantFilter, UserRateLimitFilter.class);
        return http.build();
    }

    private static AuthenticationEntryPoint problemEntryPoint(ObjectMapper mapper) {
        return (request, response, ex) -> {
            response.setStatus(HttpStatus.UNAUTHORIZED.value());
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            mapper.writeValue(response.getOutputStream(),
                ProblemDetails.create(HttpStatus.UNAUTHORIZED, "Auth.Unauthenticated", "Authentication is required."));
        };
    }

    private static AccessDeniedHandler problemAccessDeniedHandler(ObjectMapper mapper) {
        return (request, response, ex) -> {
            response.setStatus(HttpStatus.FORBIDDEN.value());
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            mapper.writeValue(response.getOutputStream(),
                ProblemDetails.create(HttpStatus.FORBIDDEN, "Access.Forbidden", "You do not have permission to perform this action."));
        };
    }
}
