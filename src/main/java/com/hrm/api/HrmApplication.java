package com.hrm.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Modular monolith root. Every direct sub-package is a feature module laid out as
 * {@code controller / service / repository / domain / dto / event}; {@code shared} is the kernel.
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class) // JWT only: no default in-memory user
@ConfigurationPropertiesScan
public class HrmApplication {

    public static void main(String[] args) {
        SpringApplication.run(HrmApplication.class, args);
    }
}
