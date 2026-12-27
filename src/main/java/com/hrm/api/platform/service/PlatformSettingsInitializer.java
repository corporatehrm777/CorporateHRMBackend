package com.hrm.api.platform.service;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/** Seeds the platform settings row on startup (before the access-control bootstrap). */
@Component
@Order(0)
@ConditionalOnProperty(name = "hrm.bootstrap.run-on-startup", havingValue = "true", matchIfMissing = true)
public class PlatformSettingsInitializer implements ApplicationRunner {

    private final PlatformSettingsService settings;

    public PlatformSettingsInitializer(PlatformSettingsService settings) {
        this.settings = settings;
    }

    @Override
    public void run(ApplicationArguments args) {
        settings.initialize();
    }
}
