package com.hrm.api.shared.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** OpenAPI metadata for the versioned feature APIs. Published only when springdoc is enabled. */
@Configuration
public class OpenApiConfig {
    private static final String BEARER_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI hrmOpenApi() {
        return new OpenAPI()
            .info(new Info()
                .title("Multi-Tenant Corporate HRMS API")
                .version("v1")
                .description("Versioned Spring Boot REST API organized as Package-by-Feature modules. "
                    + "Errors use RFC 7807 Problem Details; browser clients access it through the Next.js BFF."))
            .tags(List.of(
                tag("access-control-controller", "Roles, permissions, users and audit access"),
                tag("assets-controller", "Asset inventory, assignment and custody history"),
                tag("assistant-controller", "Grounded HR assistant and knowledge articles"),
                tag("attendance-controller", "Punches, daily records, corrections and regularization"),
                tag("auth-controller", "Authentication, refresh tokens and current session"),
                tag("biometrics-controller", "Biometric devices, integrations, sync and unmapped punches"),
                tag("communications-controller", "Announcements, notifications, events and celebrations"),
                tag("dashboards-controller", "Role-specific dashboard summaries"),
                tag("device-push-controller", "HMAC-authenticated biometric device ingestion"),
                tag("employees-controller", "Employee profiles, lifecycle, documents and history"),
                tag("expenses-controller", "Expense categories, claims, approvals and receipts"),
                tag("helpdesk-controller", "Helpdesk categories, tickets, assignment and comments"),
                tag("holidays-controller", "Calendars, holidays and employee applicability"),
                tag("leave-controller", "Leave types, policies, balances, requests and approvals"),
                tag("metadata-controller", "Runtime enum and option metadata"),
                tag("onboarding-controller", "Transactional employee and account onboarding"),
                tag("organization-controller", "Branches, departments, designations and hierarchy"),
                tag("payroll-controller", "Salary structures, payroll runs and payslips"),
                tag("performance-controller", "Goals, review cycles and performance reviews"),
                tag("platform-controller", "Platform-wide policy configuration"),
                tag("recruitment-controller", "Openings, candidates, interviews, offers and hiring"),
                tag("reports-controller", "Report catalog, previews and exports"),
                tag("shifts-controller", "Shifts, policies, rotations, assignments and weekly offs"),
                tag("tenants-controller", "Tenant lifecycle, settings, history and usage"),
                tag("training-controller", "Courses, sessions, enrollment and outcomes"),
                tag("workforce-controller", "Headcount plans and workforce insights")
            ))
            .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME))
            .components(new Components()
                .addSecuritySchemes(BEARER_SCHEME, new SecurityScheme()
                    .name(BEARER_SCHEME)
                    .type(SecurityScheme.Type.HTTP)
                    .scheme("bearer")
                    .bearerFormat("JWT")));
    }

    private static Tag tag(String name, String description) {
        return new Tag().name(name).description(description);
    }
}
