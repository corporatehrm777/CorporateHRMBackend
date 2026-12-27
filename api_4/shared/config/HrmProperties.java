package com.hrm.api.shared.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Typed, validated application settings ({@code hrm.*}). The application fails fast at startup
 * when a required secret is missing or too short instead of running with an insecure default.
 *
 * <p>Business defaults that a company can later change (leave types, default shift, states,
 * weekly offs) live under {@code hrm.provisioning} and are copied into a tenant's own records when
 * the tenant is created. Platform-wide policies (password rules, lockout, default time zone) are
 * seeded once into the {@code platform_settings} table and then managed by the Super Admin.
 */
@Validated
@ConfigurationProperties(prefix = "hrm")
public record HrmProperties(
    @Valid @NotNull Jwt jwt,
    @Valid @NotNull Crypto crypto,
    @Valid @NotNull Cors cors,
    @Valid @NotNull Biometrics biometrics,
    @Valid @NotNull Storage storage,
    @Valid @NotNull Security security,
    @Valid @NotNull Limits limits,
    @Valid @NotNull Dashboard dashboard,
    @Valid @NotNull Notifications notifications,
    @Valid @NotNull Provisioning provisioning,
    @Valid @NotNull Bootstrap bootstrap,
    @Valid @NotNull Leave leave,
    @Valid @NotNull Assistant assistant
) {
    public record Jwt(
        @NotBlank String issuer,
        @NotBlank String audience,
        @NotBlank @Size(min = 32, message = "must be at least 32 characters") String signingKey,
        @Min(1) long accessTokenMinutes,
        @Min(1) long refreshTokenDays,
        @Min(512) @Max(32768) int maxTokenLength
    ) {}

    public record Crypto(@NotBlank @Size(min = 32, message = "must be at least 32 characters") String credentialSecret) {}

    public record Cors(@NotEmpty List<String> allowedOrigins) {}

    public record Biometrics(
        boolean enableScheduledSync,
        /** How often the scheduler wakes up; each configuration's own interval decides whether it is due. */
        @NotNull Duration syncInterval,
        @NotNull Duration connectTimeout,
        @NotNull Duration readTimeout,
        List<String> allowedHosts,
        boolean allowInsecureTargets,
        /** Maximum clock skew accepted for signed device pushes. */
        @NotNull Duration deviceSignatureTolerance,
        /** Largest accepted device push body. */
        @Positive int maxPushBytes,
        /** Punches stamped further than this in the future are rejected as invalid (ATT-004). */
        @NotNull Duration futurePunchTolerance
    ) {
        public List<String> allowedHostsOrEmpty() {
            return allowedHosts == null ? List.of() : allowedHosts;
        }
    }

    public record Storage(
        @NotBlank String documentsRoot,
        @Positive long maxDocumentBytes,
        @NotEmpty List<String> allowedContentTypes
    ) {}

    public record Security(
        @Min(1) int maxFailedLogins,
        @NotNull Duration lockoutDuration,
        @Valid @NotNull Password password,
        @Valid @NotNull PublicRateLimits publicRateLimits,
        @Valid @NotNull UserRateLimits userRateLimits,
        /** Peers whose X-Forwarded-For is believed (IP literals or CIDR blocks), normally only the BFF. */
        List<String> trustedProxies
    ) {
        public List<String> trustedProxiesOrEmpty() {
            return trustedProxies == null ? List.of() : trustedProxies;
        }

        /** Per signed-in user request budget; {@code expensivePathPrefixes} share a smaller extra budget. */
        public record UserRateLimits(
            @NotNull Duration window,
            @Min(1) int requests,
            @Min(1) int expensiveRequests,
            List<String> expensivePathPrefixes,
            @Min(100) int maxTrackedUsers
        ) {
            public List<String> expensivePathPrefixesOrEmpty() {
                return expensivePathPrefixes == null ? List.of() : expensivePathPrefixes;
            }
        }

        /** Application-level protection for anonymous endpoints; an ingress/WAF remains the outer DDoS boundary. */
        public record PublicRateLimits(
            @NotNull Duration window,
            @Min(1) int loginRequests,
            @Min(1) int refreshRequests,
            @Min(1) int devicePushRequests,
            @Min(100) int maxTrackedClients
        ) {}
        /** Initial password rules; the live rules are managed in platform settings. */
        public record Password(
            @Min(6) @Max(128) int minLength,
            @Min(8) @Max(256) int maxLength,
            boolean requireUppercase,
            boolean requireLowercase,
            boolean requireDigit,
            boolean requireSpecial
        ) {}
    }


    /** Guardrails that keep single requests bounded. */
    public record Limits(
        @Min(1) @Max(366) int maxProcessingDays,
        @Min(1) @Max(366) int maxSyncDays,
        @Min(1) @Max(3660) int maxReportRangeDays,
        /** How far back non-finalized attendance is recalculated automatically after a shift change. */
        @Min(0) @Max(366) int autoRecalculationDays,
        /** Range used by list endpoints when the caller gives no dates. */
        @Min(1) @Max(366) int defaultQueryRangeDays,
        /** Attempts for work that can lose an optimistic-lock race (e.g. manual and background recalculation). */
        @Min(1) @Max(10) int concurrencyRetryAttempts,
        /** Default and maximum rows returned by a paged API. */
        @Min(1) @Max(200) int defaultPageSize,
        @Min(1) @Max(1000) int maxPageSize,
        /** SQL Server has a 2,100-parameter limit; keep batched IN predicates below it. */
        @Min(1) @Max(2000) int inClauseChunkSize,
        /** Bounded list endpoints and maintenance batches. */
        @Min(1) @Max(10000) int rawPunchListLimit,
        @Min(1) @Max(50000) int unmappedPunchBatchLimit,
        @Min(1) @Max(10000) int workflowListLimit,
        @Min(1) @Max(10000) int historyListLimit,
        /** Maximum persisted provider error detail (prevents unbounded external text). */
        @Min(64) @Max(4000) int notificationErrorMaxLength
    ) {}

    public record Dashboard(
        @Min(1) @Max(90) int attendanceHistoryDays,
        @Min(1) @Max(50) int upcomingItems,
        @Min(1) @Max(90) int trendDays,
        @Min(1) @Max(366) int analyticsDefaultRangeDays,
        @Min(1) @Max(366) int celebrationsDaysAhead,
        /** Upper bounds (years of service) of the tenure distribution buckets, ascending. */
        @NotEmpty List<@Positive Integer> tenureBucketYears
    ) {}

    public record Notifications(@Valid @NotNull Email email) {
        public enum EmailProvider { LOG, SMTP }

        public record Email(
            @NotNull EmailProvider provider,
            @NotBlank String fromAddress,
            String fromName,
            String replyTo,
            @NotNull String subjectPrefix,
            /** Public URL of the web app, used for links in emails. */
            @NotBlank String appBaseUrl,
            /** Delivery attempts per email before it is marked failed. */
            @Min(1) @Max(10) int maxAttempts,
            @NotNull Duration retryBackoff,
            @Valid @NotNull Smtp smtp
        ) {}

        public record Smtp(
            String host,
            @Min(1) @Max(65535) int port,
            String username,
            String password,
            boolean auth,
            boolean startTls,
            @NotNull Duration connectTimeout,
            @NotNull Duration readTimeout
        ) {}
    }

    /** Defaults copied into every newly created tenant; each company can change them afterwards. */
    public record Provisioning(
        @NotBlank String defaultTimeZone,
        @NotBlank String defaultCountry,
        List<@Valid StateSeed> states,
        List<@Valid LeaveTypeSeed> leaveTypes,
        List<DayOfWeek> weeklyOffDays,
        @Valid ShiftSeed defaultShift,
        @Valid @NotNull PolicySeed defaultShiftPolicy,
        @Valid @NotNull CompanySettingsSeed companySettings,
        @Valid @NotNull PayrollSeed payroll
    ) {
        /** Initial payroll rules of a company (PND-016); the company edits its own copy. */
        public record PayrollSeed(
            @NotBlank @Size(min = 3, max = 3) String currencyCode,
            /** CalendarDays or FixedDays. */
            @NotBlank String payDayBasis,
            @Min(1) @Max(31) int fixedDaysPerMonth,
            @NotNull @PositiveOrZero BigDecimal halfDayLopFraction,
            boolean exceptionDaysPayable,
            boolean unrecordedDaysPayable
        ) {}

        public List<StateSeed> statesOrEmpty() { return states == null ? List.of() : states; }
        public List<LeaveTypeSeed> leaveTypesOrEmpty() { return leaveTypes == null ? List.of() : leaveTypes; }
        public List<DayOfWeek> weeklyOffDaysOrEmpty() { return weeklyOffDays == null ? List.of() : weeklyOffDays; }

        public record StateSeed(@NotBlank String code, @NotBlank String name, String country) {}

        public record LeaveTypeSeed(
            @NotBlank String code,
            @NotBlank String name,
            boolean paid,
            boolean requiresDocument,
            @NotNull @PositiveOrZero BigDecimal annualEntitlement,
            @NotNull @PositiveOrZero BigDecimal maxCarryForward,
            /** Annual or Monthly. */
            @NotBlank String accrualFrequency,
            boolean allowHalfDay,
            @Min(0) int minNoticeDays
        ) {}

        /** Initial company settings of a new tenant. */
        public record CompanySettingsSeed(
            @Min(0) @Max(31) int monthlyLateArrivalLimit,
            /** None, NotifyManager or NotifyManagerAndHr. */
            @NotBlank String lateEscalation,
            @Min(0) @Max(3600) int duplicatePunchWindowSeconds,
            @Min(5) @Max(1440) int attendanceAutoSyncIntervalMinutes,
            boolean enableEmailNotifications,
            boolean enableBirthdayVisibility,
            boolean enableWorkAnniversaryVisibility,
            boolean requireHrApprovalForLeave,
            boolean requireHrApprovalForRegularization,
            @Min(0) @Max(50) int maxOptionalHolidaysPerYear
        ) {}

        public record PolicySeed(
            @NotBlank String name,
            @Min(0) @Max(720) int earlyPunchWindowMinutes,
            @Min(1) @Max(24) int maxShiftSpanHours,
            @Min(0) int earlyDepartureGraceMinutes,
            /** HalfDay, Absent or AttendanceException. */
            @NotBlank String shortDayStatus,
            boolean deductConfiguredBreakIfNoBreakPunch,
            boolean allowMultipleBreaks,
            boolean punchesOverrideNonWorkingDay,
            BigDecimal overtimeThresholdHours
        ) {}

        public record ShiftSeed(
            @NotBlank String code,
            @NotBlank String name,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime,
            @Min(0) int gracePeriodMinutes,
            @Min(0) int breakDurationMinutes,
            @NotNull BigDecimal expectedWorkingHours,
            @NotNull BigDecimal minHoursFullDay,
            @NotNull BigDecimal minHoursHalfDay,
            @NotNull BigDecimal minHoursAbsentThreshold
        ) {}
    }

    /** Leave accrual job (monthly / annual credits and carry-forward). */
    public record Leave(boolean enableScheduledAccrual, @NotBlank String accrualCron) {}

    /**
     * HR assistant. {@code NONE} answers from published knowledge articles only (no data leaves the
     * server); {@code OPENAI_COMPATIBLE} sends the question and the selected context to a chat-completions
     * endpoint (PND-017). Personal context (the caller's own leave and holidays) is included only when
     * {@code includePersonalContext} is enabled.
     */
    public record Assistant(
        @NotNull AssistantProvider provider,
        String baseUrl,
        String model,
        String apiKey,
        @NotNull Duration timeout,
        @Min(16) @Max(8000) int maxOutputTokens,
        @Min(10) @Max(8000) int maxQuestionLength,
        @Min(1) @Max(20) int maxContextArticles,
        @Min(1) @Max(10000) int maxArticlesScanned,
        @Min(1) @Max(500) int historyLimit,
        boolean includePersonalContext
    ) {
        public enum AssistantProvider { NONE, OPENAI_COMPATIBLE }

        public boolean generative() {
            return provider == AssistantProvider.OPENAI_COMPATIBLE;
        }

        @Override
        public String toString() {
            return "Assistant[provider=" + provider + ", model=" + model + ", apiKey=***]";
        }
    }

    /** First platform administrator, created once when no Super Admin exists. */
    public record Bootstrap(String adminEmail, String adminPassword, String adminFullName) {
        public boolean hasAdmin() {
            return adminEmail != null && !adminEmail.isBlank() && adminPassword != null && !adminPassword.isBlank();
        }
    }
}
