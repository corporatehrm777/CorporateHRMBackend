package com.hrm.api.shared.web;

import com.hrm.api.shared.security.JwtAuthenticationFilter;
import com.hrm.api.shared.security.PublicEndpointRateLimitFilter;
import com.hrm.api.shared.security.UserRateLimitFilter;
import com.hrm.api.shared.tenancy.TenantResolutionFilter;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * These filters run inside the Spring Security chain (see SecurityConfig). Disabling their servlet
 * container registration stops Spring Boot from also running them a second time outside the chain.
 */
@Configuration
public class FilterRegistrationConfig {

    @Bean
    public FilterRegistrationBean<CorrelationIdFilter> correlationIdFilterRegistration(CorrelationIdFilter filter) {
        return disabled(filter);
    }

    @Bean
    public FilterRegistrationBean<JwtAuthenticationFilter> jwtFilterRegistration(JwtAuthenticationFilter filter) {
        return disabled(filter);
    }

    @Bean
    public FilterRegistrationBean<TenantResolutionFilter> tenantFilterRegistration(TenantResolutionFilter filter) {
        return disabled(filter);
    }

    @Bean
    public FilterRegistrationBean<PublicEndpointRateLimitFilter> publicRateLimitFilterRegistration(PublicEndpointRateLimitFilter filter) {
        return disabled(filter);
    }

    @Bean
    public FilterRegistrationBean<UserRateLimitFilter> userRateLimitFilterRegistration(UserRateLimitFilter filter) {
        return disabled(filter);
    }

    private static <T extends jakarta.servlet.Filter> FilterRegistrationBean<T> disabled(T filter) {
        FilterRegistrationBean<T> registration = new FilterRegistrationBean<>(filter);
        registration.setEnabled(false);
        return registration;
    }
}
