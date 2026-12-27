package com.hrm.api.shared.config;

import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.DeserializationFeature;

/** Keeps optional record components backward-compatible while Bean Validation enforces required fields. */
@Configuration
public class JacksonConfig {

    @Bean
    JsonMapperBuilderCustomizer optionalRecordComponents() {
        return builder -> builder.disable(
            DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES,
            DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES);
    }
}
