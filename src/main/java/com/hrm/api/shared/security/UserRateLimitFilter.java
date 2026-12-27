package com.hrm.api.shared.security;

import tools.jackson.databind.ObjectMapper;
import com.hrm.api.shared.config.HrmProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Clock;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Per-user request budget for authenticated API calls (runs after JWT authentication). Expensive paths
 * listed in {@code hrm.security.user-rate-limits.expensive-path-prefixes} (assistant, exports) get a
 * smaller budget of their own, so one account cannot monopolize the server.
 */
@Component
public class UserRateLimitFilter extends OncePerRequestFilter {

    private final HrmProperties.Security.UserRateLimits limits;
    private final RateLimitResponder responder;
    private final FixedWindowRateLimiter limiter;

    public UserRateLimitFilter(HrmProperties properties, ObjectMapper mapper, Clock clock) {
        this.limits = properties.security().userRateLimits();
        this.responder = new RateLimitResponder(mapper);
        this.limiter = new FixedWindowRateLimiter(clock, limits.window(), limits.maxTrackedUsers());
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return CurrentUser.getPrincipalOrNull() == null;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
        throws ServletException, IOException {
        String user = CurrentUser.getPrincipalOrNull().userId().toString();
        String path = request.getRequestURI();
        boolean expensive = limits.expensivePathPrefixesOrEmpty().stream().anyMatch(path::startsWith);
        boolean allowed = limiter.tryAcquire("all:" + user, limits.requests())
            && (!expensive || limiter.tryAcquire("expensive:" + user, limits.expensiveRequests()));
        if (!allowed) {
            responder.reject(response, limiter.windowSeconds());
            return;
        }
        filterChain.doFilter(request, response);
    }
}
