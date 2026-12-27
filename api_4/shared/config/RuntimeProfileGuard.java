package com.hrm.api.shared.config;

import java.util.Set;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/** Prevents a packaged service from silently starting against an embedded database. */
@Component
public class RuntimeProfileGuard {

    private static final Set<String> SUPPORTED = Set.of("dev", "test", "sqlserver", "postgresql");

    public RuntimeProfileGuard(Environment environment) {
        for (String profile : environment.getActiveProfiles()) {
            if (SUPPORTED.contains(profile)) {
                return;
            }
        }
        throw new IllegalStateException(
            "An explicit runtime profile is required: dev, test, sqlserver, or postgresql. Packaged services must use sqlserver or postgresql.");
    }
}
