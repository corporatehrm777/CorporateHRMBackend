package com.hrm.api.shared.security;

import tools.jackson.databind.ObjectMapper;
import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.shared.web.ClientAddressResolver;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Per-source fixed-window limiter for anonymous authentication and device-push endpoints. The source is
 * the client address from {@link ClientAddressResolver}: forwarded headers count only when they come
 * from a trusted proxy (the BFF), so the whole user base never shares one bucket and a forged header
 * from the internet changes nothing. Production ingress must also enforce connection and distributed limits.
 */
@Component
public class PublicEndpointRateLimitFilter extends OncePerRequestFilter {

    private static final Pattern DEVICE_PUSH = Pattern.compile(
        "^/api/v1/biometrics/devices/([0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})/punches$");

    private final HrmProperties.Security.PublicRateLimits limits;
    private final ClientAddressResolver clientAddresses;
    private final RateLimitResponder responder;
    private final FixedWindowRateLimiter limiter;

    public PublicEndpointRateLimitFilter(HrmProperties properties, ClientAddressResolver clientAddresses, ObjectMapper mapper, Clock clock) {
        this.limits = properties.security().publicRateLimits();
        this.clientAddresses = clientAddresses;
        this.responder = new RateLimitResponder(mapper);
        this.limiter = new FixedWindowRateLimiter(clock, limits.window(), limits.maxTrackedClients());
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return ruleFor(request) == null;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
        throws ServletException, IOException {
        Rule rule = ruleFor(request);
        if (rule != null && !limiter.tryAcquire(rule.scope() + ':' + clientAddresses.resolve(request), rule.maxRequests())) {
            responder.reject(response, limiter.windowSeconds());
            return;
        }
        filterChain.doFilter(request, response);
    }

    private Rule ruleFor(HttpServletRequest request) {
        if (!"POST".equalsIgnoreCase(request.getMethod())) {
            return null;
        }
        String path = request.getRequestURI();
        if ("/api/v1/auth/login".equals(path)) {
            return new Rule("login", limits.loginRequests());
        }
        if ("/api/v1/auth/refresh".equals(path)) {
            return new Rule("refresh", limits.refreshRequests());
        }
        var match = DEVICE_PUSH.matcher(path);
        return match.matches() ? new Rule("device:" + match.group(1).toLowerCase(Locale.ROOT), limits.devicePushRequests()) : null;
    }

    private record Rule(String scope, int maxRequests) {}
}
