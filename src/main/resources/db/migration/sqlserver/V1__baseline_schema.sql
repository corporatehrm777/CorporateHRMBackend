-- Baseline schema generated from the JPA model by SchemaExportTool (test scope).
-- Do not edit: add new versioned migrations for every schema change.

    create table announcement_targets (
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        announcement_id uniqueidentifier not null,
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        target_entity_id uniqueidentifier,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        target_type nvarchar(24) not null check ((target_type in ('Company','Branch','Department','Designation','Employee'))),
        primary key (id)
    );

    create table announcements (
        is_published bit not null,
        created_at_utc datetimeoffset(7) not null,
        expires_at_utc datetimeoffset(7),
        published_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        published_by_user_id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        priority nvarchar(24) not null check ((priority in ('Normal','Important','Urgent'))),
        title nvarchar(200) not null,
        body nvarchar(4000) not null,
        primary key (id)
    );

    create table attendance_adjustments (
        approved_at_utc datetimeoffset(7) not null,
        corrected_first_in_utc datetimeoffset(7),
        corrected_last_out_utc datetimeoffset(7),
        created_at_utc datetimeoffset(7) not null,
        original_first_in_utc datetimeoffset(7),
        original_last_out_utc datetimeoffset(7),
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        adjusted_by_user_id uniqueidentifier not null,
        attendance_record_id uniqueidentifier not null,
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        regularization_request_id uniqueidentifier,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        corrected_status nvarchar(32) not null check ((corrected_status in ('Present','Absent','HalfDay','WeeklyOff','Holiday','Leave','WorkFromHome','OnDuty','MissingPunch','AttendanceException'))),
        original_status nvarchar(32) not null check ((original_status in ('Present','Absent','HalfDay','WeeklyOff','Holiday','Leave','WorkFromHome','OnDuty','MissingPunch','AttendanceException'))),
        adjustment_reason nvarchar(500) not null,
        primary key (id)
    );

    create table attendance_details (
        duration_minutes int not null,
        sequence_order int not null,
        created_at_utc datetimeoffset(7) not null,
        end_utc datetimeoffset(7),
        row_version bigint not null,
        start_utc datetimeoffset(7) not null,
        updated_at_utc datetimeoffset(7),
        attendance_record_id uniqueidentifier not null,
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        interval_type nvarchar(24) not null check ((interval_type in ('Work','Break','Invalid'))),
        notes nvarchar(300),
        primary key (id)
    );

    create table attendance_records (
        attendance_date date not null,
        break_minutes int not null,
        early_departure_minutes int not null,
        gross_minutes int not null,
        has_configuration_exception bit not null,
        has_invalid_sequence bit not null,
        has_missing_punch bit not null,
        is_early_departure bit not null,
        is_finalized bit not null,
        is_late_arrival bit not null,
        late_minutes int not null,
        net_working_minutes int not null,
        overtime_minutes int not null,
        created_at_utc datetimeoffset(7) not null,
        finalized_at_utc datetimeoffset(7),
        first_punch_in_utc datetimeoffset(7),
        last_punch_out_utc datetimeoffset(7),
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        employee_id uniqueidentifier not null,
        id uniqueidentifier not null,
        shift_id uniqueidentifier,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        status nvarchar(32) not null check ((status in ('Present','Absent','HalfDay','WeeklyOff','Holiday','Leave','WorkFromHome','OnDuty','MissingPunch','AttendanceException'))),
        shift_name_snapshot nvarchar(150),
        exception_notes nvarchar(500),
        primary key (id)
    );

    create table attendance_regularization_requests (
        attendance_date date not null,
        created_at_utc datetimeoffset(7) not null,
        existing_first_in_utc datetimeoffset(7),
        existing_last_out_utc datetimeoffset(7),
        hr_reviewed_at_utc datetimeoffset(7),
        manager_reviewed_at_utc datetimeoffset(7),
        requested_in_utc datetimeoffset(7) not null,
        requested_out_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        attendance_record_id uniqueidentifier,
        created_by_user_id uniqueidentifier,
        employee_id uniqueidentifier not null,
        hr_reviewer_id uniqueidentifier,
        id uniqueidentifier not null,
        manager_reviewer_id uniqueidentifier,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        requested_status nvarchar(32) not null check ((requested_status in ('Present','Absent','HalfDay','WeeklyOff','Holiday','Leave','WorkFromHome','OnDuty','MissingPunch','AttendanceException'))),
        status nvarchar(32) not null check ((status in ('Pending','ManagerApproved','Approved','Rejected','Cancelled'))),
        supporting_document_content_type nvarchar(128),
        supporting_document_name nvarchar(260),
        supporting_document_storage_key nvarchar(400),
        reviewer_comment nvarchar(500),
        reason nvarchar(600) not null,
        primary key (id)
    );

    create table audit_logs (
        row_version bigint not null,
        timestamp_utc datetimeoffset(7) not null,
        actor_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier,
        action nvarchar(50) not null,
        correlation_id nvarchar(100),
        entity_id nvarchar(100) not null,
        entity_name nvarchar(100) not null,
        actor_email nvarchar(200),
        new_values_json varchar(max),
        old_values_json varchar(max),
        primary key (id)
    );

    create table biometric_api_configurations (
        is_enabled bit not null,
        sync_interval_minutes int,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        auth_type nvarchar(32) not null check ((auth_type in ('None','ApiKeyHeader','BearerToken','Basic'))),
        provider_type nvarchar(32) not null check ((provider_type in ('GenericRest','WebhookPush','Simulator'))),
        device_time_zone nvarchar(64),
        api_key_header_name nvarchar(100),
        name nvarchar(150) not null,
        base_url nvarchar(500),
        encrypted_credentials nvarchar(4000),
        field_mapping_json nvarchar(4000),
        primary key (id)
    );

    create table biometric_machines (
        is_active bit not null,
        created_at_utc datetimeoffset(7) not null,
        last_successful_sync_utc datetimeoffset(7),
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        webhook_last_used_at_utc datetimeoffset(7),
        webhook_secret_created_at_utc datetimeoffset(7),
        api_configuration_id uniqueidentifier not null,
        branch_id uniqueidentifier not null,
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        device_code nvarchar(64) not null,
        ip_address nvarchar(64),
        serial_number nvarchar(100),
        location_label nvarchar(150),
        machine_name nvarchar(150) not null,
        webhook_secret_encrypted nvarchar(500),
        primary key (id)
    );

    create table biometric_sync_logs (
        duplicates_skipped int not null,
        range_from_date date,
        range_to_date date,
        records_inserted int not null,
        records_retrieved int not null,
        rejected_count int not null,
        retry_count int not null,
        unmapped_count int not null,
        completed_at_utc datetimeoffset(7),
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        started_at_utc datetimeoffset(7) not null,
        updated_at_utc datetimeoffset(7),
        api_configuration_id uniqueidentifier not null,
        biometric_machine_id uniqueidentifier,
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        parent_sync_log_id uniqueidentifier,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        status nvarchar(24) not null check ((status in ('Success','PartialFailure','Failed'))),
        trigger_mode nvarchar(24) not null check ((trigger_mode in ('Scheduled','Manual','Webhook','Retry','Import'))),
        error_message nvarchar(1000),
        primary key (id)
    );

    create table branch_holiday_mappings (
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        branch_id uniqueidentifier not null,
        created_by_user_id uniqueidentifier,
        holiday_calendar_id uniqueidentifier not null,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        primary key (id)
    );

    create table branch_shift_assignments (
        effective_from date not null,
        effective_to date,
        is_active bit not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        branch_id uniqueidentifier not null,
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        rotation_id uniqueidentifier,
        shift_id uniqueidentifier,
        shift_policy_id uniqueidentifier,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        primary key (id)
    );

    create table branches (
        is_active bit not null,
        is_headquarters bit not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        state_id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        postal_code nvarchar(24),
        branch_code nvarchar(32) not null,
        phone nvarchar(32),
        city nvarchar(100) not null,
        name nvarchar(150) not null,
        address nvarchar(400),
        primary key (id)
    );

    create table company_default_shift (
        effective_from date not null,
        effective_to date,
        is_active bit not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        rotation_id uniqueidentifier,
        shift_id uniqueidentifier,
        shift_policy_id uniqueidentifier,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        primary key (id)
    );

    create table company_events (
        event_date date not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        branch_id uniqueidentifier,
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        category nvarchar(64),
        location nvarchar(200),
        title nvarchar(200) not null,
        description nvarchar(1500),
        primary key (id)
    );

    create table company_settings (
        attendance_auto_sync_interval_minutes int not null,
        duplicate_punch_window_seconds int not null,
        enable_birthday_visibility bit not null,
        enable_email_notifications bit not null,
        enable_work_anniversary_visibility bit not null,
        max_optional_holidays_per_year int not null,
        monthly_late_arrival_limit int not null,
        require_hr_approval_for_leave bit not null,
        require_hr_approval_for_regularization bit not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        late_escalation nvarchar(32) not null check ((late_escalation in ('None','NotifyManager','NotifyManagerAndHr'))),
        default_time_zone_id nvarchar(64) not null,
        primary key (id)
    );

    create table department_shift_assignments (
        effective_from date not null,
        effective_to date,
        is_active bit not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        department_id uniqueidentifier not null,
        id uniqueidentifier not null,
        rotation_id uniqueidentifier,
        shift_id uniqueidentifier,
        shift_policy_id uniqueidentifier,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        primary key (id)
    );

    create table departments (
        is_active bit not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        head_employee_id uniqueidentifier,
        id uniqueidentifier not null,
        parent_department_id uniqueidentifier,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        code nvarchar(32) not null,
        name nvarchar(150) not null,
        description nvarchar(400),
        primary key (id)
    );

    create table designations (
        grade_level int not null,
        is_active bit not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        code nvarchar(32) not null,
        title nvarchar(150) not null,
        description nvarchar(400),
        primary key (id)
    );

    create table employee_documents (
        is_confidential bit not null,
        is_current bit not null,
        version int not null,
        archived_at_utc datetimeoffset(7),
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        size_bytes bigint not null,
        updated_at_utc datetimeoffset(7),
        uploaded_at_utc datetimeoffset(7) not null,
        created_by_user_id uniqueidentifier,
        document_group_id uniqueidentifier not null,
        employee_id uniqueidentifier not null,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        uploaded_by_user_id uniqueidentifier not null,
        category nvarchar(40) not null check ((category in ('Identity','Contract','OfferLetter','Tax','Certification','ExitClearance','Other'))),
        content_type nvarchar(120) not null,
        title nvarchar(200) not null,
        file_name nvarchar(260) not null,
        version_notes nvarchar(300),
        storage_key nvarchar(500) not null,
        primary key (id)
    );

    create table employee_employment_details (
        exit_date date,
        is_exit_cleared bit not null,
        joining_date date not null,
        last_working_day date,
        probation_end_date date,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        employee_id uniqueidentifier not null,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        employment_status nvarchar(32) not null check ((employment_status in ('Active','OnNotice','Resigned','Terminated','Inactive'))),
        employment_type nvarchar(32) not null check ((employment_type in ('FullTime','PartTime','Contract','Intern'))),
        probation_status nvarchar(32) not null check ((probation_status in ('OnProbation','Confirmed','Extended'))),
        resignation_reason nvarchar(500),
        exit_clearance_notes nvarchar(1000),
        primary key (id)
    );

    create table employee_holiday_assignments (
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        selected_at_utc datetimeoffset(7) not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        employee_id uniqueidentifier not null,
        holiday_id uniqueidentifier not null,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        primary key (id)
    );

    create table employee_leave_balances (
        accrued numeric(6,2) not null,
        adjusted numeric(6,2) not null,
        leave_year int not null,
        opening_balance numeric(6,2) not null,
        pending numeric(6,2) not null,
        used numeric(6,2) not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        employee_id uniqueidentifier not null,
        id uniqueidentifier not null,
        leave_type_id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        primary key (id)
    );

    create table employee_personal_details (
        date_of_birth date,
        show_anniversary_to_peers bit not null,
        show_birthday_to_peers bit not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        employee_id uniqueidentifier not null,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        contact_number nvarchar(32),
        emergency_contact_phone nvarchar(32),
        emergency_contact_relation nvarchar(60),
        emergency_contact_name nvarchar(150),
        personal_email nvarchar(200),
        address nvarchar(500),
        primary key (id)
    );

    create table employee_reporting_history (
        effective_from date not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        employee_id uniqueidentifier not null,
        id uniqueidentifier not null,
        new_manager_id uniqueidentifier,
        previous_manager_id uniqueidentifier,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        reason nvarchar(400),
        primary key (id)
    );

    create table employee_salary_details (
        annual_ctc numeric(14,2) not null,
        effective_from date not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        employee_id uniqueidentifier not null,
        id uniqueidentifier not null,
        salary_structure_id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        primary key (id)
    );

    create table employee_shift_assignments (
        effective_from date not null,
        effective_to date,
        is_active bit not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        employee_id uniqueidentifier not null,
        id uniqueidentifier not null,
        rotation_id uniqueidentifier,
        shift_id uniqueidentifier,
        shift_policy_id uniqueidentifier,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        primary key (id)
    );

    create table employee_status_history (
        effective_from date not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        employee_id uniqueidentifier not null,
        id uniqueidentifier not null,
        new_branch_id uniqueidentifier,
        new_department_id uniqueidentifier,
        previous_branch_id uniqueidentifier,
        previous_department_id uniqueidentifier,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        new_status nvarchar(32) not null check ((new_status in ('Active','OnNotice','Resigned','Terminated','Inactive'))),
        previous_status nvarchar(32) not null check ((previous_status in ('Active','OnNotice','Resigned','Terminated','Inactive'))),
        reason nvarchar(400),
        primary key (id)
    );

    create table employees (
        attendance_processing_enabled bit not null,
        is_deleted bit not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        branch_id uniqueidentifier not null,
        created_by_user_id uniqueidentifier,
        department_id uniqueidentifier not null,
        designation_id uniqueidentifier not null,
        id uniqueidentifier not null,
        reporting_manager_id uniqueidentifier,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        employee_code nvarchar(32) not null,
        biometric_employee_code nvarchar(64),
        full_name nvarchar(200) not null,
        work_email nvarchar(200) not null,
        primary key (id)
    );

    create table holiday_calendars (
        calendar_year int not null,
        is_active bit not null,
        is_default bit not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        state_id uniqueidentifier,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        scope_type nvarchar(24) not null check ((scope_type in ('CompanyWide','StateWise','BranchWise'))),
        name nvarchar(150) not null,
        primary key (id)
    );

    create table holidays (
        holiday_date date not null,
        is_optional bit not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        holiday_calendar_id uniqueidentifier not null,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        name nvarchar(150) not null,
        description nvarchar(400),
        primary key (id)
    );

    create table late_arrival_escalations (
        late_count int not null,
        monthly_limit int not null,
        year_month nvarchar(7) not null,
        created_at_utc datetimeoffset(7) not null,
        escalated_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        employee_id uniqueidentifier not null,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        primary key (id)
    );

    create table leave_applications (
        counts_holidays bit not null,
        counts_weekly_offs bit not null,
        from_date date not null,
        is_half_day bit not null,
        to_date date not null,
        total_days numeric(5,2) not null,
        applied_at_utc datetimeoffset(7) not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        employee_id uniqueidentifier not null,
        id uniqueidentifier not null,
        leave_type_id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        status nvarchar(32) not null check ((status in ('PendingManager','PendingHr','Approved','Rejected','Cancelled'))),
        supporting_document_name nvarchar(260),
        reason nvarchar(600) not null,
        primary key (id)
    );

    create table leave_approvals (
        approval_level int not null,
        created_at_utc datetimeoffset(7) not null,
        decided_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        approver_user_id uniqueidentifier not null,
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        leave_application_id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        decision nvarchar(24) not null check ((decision in ('Approved','Rejected'))),
        comments nvarchar(500),
        primary key (id)
    );

    create table leave_policies (
        allow_cancellation_after_approval bit not null,
        allow_half_day bit not null,
        allow_negative_balance bit not null,
        annual_entitlement numeric(5,2) not null,
        count_holidays_as_leave bit not null,
        count_weekly_offs_as_leave bit not null,
        max_carry_forward numeric(5,2) not null,
        min_notice_days int not null,
        require_confirmed_probation bit not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        leave_type_id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        accrual_frequency nvarchar(24) not null check ((accrual_frequency in ('Annual','Monthly'))),
        applicable_employment_type nvarchar(24) check ((applicable_employment_type in ('FullTime','PartTime','Contract','Intern'))),
        approval_levels nvarchar(24) check ((approval_levels in ('ManagerOnly','ManagerThenHr','HrOnly'))),
        name nvarchar(150) not null,
        primary key (id)
    );

    create table leave_transactions (
        balance_after numeric(6,2) not null,
        days numeric(6,2) not null,
        accrual_period nvarchar(7),
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        employee_id uniqueidentifier not null,
        id uniqueidentifier not null,
        leave_application_id uniqueidentifier,
        leave_type_id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        transaction_type nvarchar(32) not null check ((transaction_type in ('Accrual','CarryForward','Hold','Debit','ReleaseHold','Reversal','ManualAdjustment'))),
        notes nvarchar(400),
        primary key (id)
    );

    create table leave_types (
        is_active bit not null,
        is_paid bit not null,
        requires_document bit not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        code nvarchar(32) not null,
        name nvarchar(120) not null,
        primary key (id)
    );

    create table notification_recipients (
        in_app bit not null,
        is_read bit not null,
        created_at_utc datetimeoffset(7) not null,
        email_attempted_at_utc datetimeoffset(7),
        read_at_utc datetimeoffset(7),
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        email_status nvarchar(16) not null check ((email_status in ('NotRequested','Pending','Sent','Failed'))),
        id uniqueidentifier not null,
        notification_id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        user_id uniqueidentifier not null,
        email_error nvarchar(500),
        primary key (id)
    );

    create table notification_settings (
        email_enabled bit not null,
        in_app_enabled bit not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        event_type nvarchar(48) not null check ((event_type in ('LeaveSubmitted','LeaveApproved','LeaveRejected','LeaveCancelled','RegularizationSubmitted','RegularizationReviewed','MissingPunch','LateArrivalLimitExceeded','Announcement','HrUpdate','BiometricSyncFailed'))),
        primary key (id)
    );

    create table notifications (
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        event_type nvarchar(64) not null,
        reference_entity nvarchar(64),
        reference_id nvarchar(64),
        title nvarchar(200) not null,
        message nvarchar(1000) not null,
        primary key (id)
    );

    create table organization_hierarchy (
        effective_from date not null,
        effective_to date,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        branch_id uniqueidentifier not null,
        created_by_user_id uniqueidentifier,
        department_id uniqueidentifier not null,
        id uniqueidentifier not null,
        manager_employee_id uniqueidentifier,
        parent_node_id uniqueidentifier,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        primary key (id)
    );

    create table payroll_runs (
        payroll_month int not null,
        payroll_year int not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        status nvarchar(24) not null check ((status in ('Draft','Calculated','Approved','Disbursed'))),
        primary key (id)
    );

    create table payslips (
        deductions_amount numeric(14,2) not null,
        gross_amount numeric(14,2) not null,
        net_amount numeric(14,2) not null,
        payable_days numeric(5,2) not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        employee_id uniqueidentifier not null,
        id uniqueidentifier not null,
        payroll_run_id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        primary key (id)
    );

    create table permissions (
        row_version bigint not null,
        id uniqueidentifier not null,
        module nvarchar(80) not null,
        code nvarchar(120) not null,
        description nvarchar(300),
        primary key (id)
    );

    create table platform_settings (
        lockout_minutes int not null,
        max_failed_logins int not null,
        password_max_length int not null,
        password_min_length int not null,
        password_require_digit bit not null,
        password_require_lowercase bit not null,
        password_require_special bit not null,
        password_require_uppercase bit not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        default_country nvarchar(64) not null,
        default_time_zone_id nvarchar(64) not null,
        primary key (id)
    );

    create table raw_punch_logs (
        is_valid_sequence bit not null,
        created_at_utc datetimeoffset(7) not null,
        punch_local_time datetime2(7) not null,
        punch_timestamp_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        batch_sync_log_id uniqueidentifier,
        biometric_machine_id uniqueidentifier,
        created_by_user_id uniqueidentifier,
        employee_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        event_type nvarchar(24) not null check ((event_type in ('In','Out','BreakOut','BreakIn'))),
        biometric_employee_code nvarchar(64) not null,
        source nvarchar(64) not null,
        deduplication_hash nvarchar(128) not null,
        validation_message nvarchar(400),
        primary key (id)
    );

    create table refresh_tokens (
        created_at_utc datetimeoffset(7) not null,
        expires_at_utc datetimeoffset(7) not null,
        revoked_at_utc datetimeoffset(7),
        row_version bigint not null,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier,
        user_id uniqueidentifier not null,
        replaced_by_token_hash nvarchar(200),
        token_hash nvarchar(200) not null,
        primary key (id)
    );

    create table role_permissions (
        row_version bigint not null,
        id uniqueidentifier not null,
        permission_id uniqueidentifier not null,
        role_id uniqueidentifier not null,
        primary key (id)
    );

    create table roles (
        is_system_role bit not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier,
        updated_by_user_id uniqueidentifier,
        name nvarchar(100) not null,
        description nvarchar(300),
        primary key (id)
    );

    create table salary_components (
        percentage_of_ctc numeric(5,2),
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        salary_structure_id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        component_type nvarchar(24) not null check ((component_type in ('Earning','Deduction'))),
        code nvarchar(32) not null,
        name nvarchar(120) not null,
        primary key (id)
    );

    create table salary_structures (
        is_active bit not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        code nvarchar(32) not null,
        name nvarchar(150) not null,
        description nvarchar(400),
        primary key (id)
    );

    create table shift_assignment_history (
        effective_from date not null,
        effective_to date,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        employee_id uniqueidentifier,
        id uniqueidentifier not null,
        rotation_id uniqueidentifier,
        shift_id uniqueidentifier,
        target_entity_id uniqueidentifier,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        assignment_level nvarchar(32) not null check ((assignment_level in ('Company','Branch','Department','Employee'))),
        action nvarchar(64) not null,
        primary key (id)
    );

    create table shift_policies (
        absent_below_hours numeric(5,2),
        allow_multiple_breaks bit not null,
        deduct_break_if_no_break_punch bit not null,
        early_departure_grace_minutes int not null,
        early_half_day_after_minutes int,
        early_punch_window_minutes int not null,
        full_day_min_hours numeric(5,2),
        grace_period_minutes int,
        half_day_min_hours numeric(5,2),
        is_default bit not null,
        late_half_day_after_minutes int,
        max_shift_span_hours int not null,
        monthly_late_limit int,
        overtime_threshold_hours numeric(5,2),
        punches_override_non_working_day bit not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        short_day_status nvarchar(32) not null check ((short_day_status in ('HalfDay','Absent','AttendanceException'))),
        name nvarchar(150) not null,
        primary key (id)
    );

    create table shift_rotation_slots (
        slot_index int not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        rotation_id uniqueidentifier not null,
        shift_id uniqueidentifier,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        primary key (id)
    );

    create table shift_rotations (
        anchor_date date not null,
        is_active bit not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        code nvarchar(32) not null,
        name nvarchar(150) not null,
        primary key (id)
    );

    create table shifts (
        break_duration_minutes int not null,
        end_time time not null,
        expected_working_hours numeric(5,2) not null,
        grace_period_minutes int not null,
        is_active bit not null,
        is_overnight bit not null,
        min_hours_absent_threshold numeric(5,2) not null,
        min_hours_full_day numeric(5,2) not null,
        min_hours_half_day numeric(5,2) not null,
        start_time time not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        code nvarchar(32) not null,
        name nvarchar(150) not null,
        primary key (id)
    );

    create table states (
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        code nvarchar(16) not null,
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        country nvarchar(80) not null,
        name nvarchar(120) not null,
        primary key (id)
    );

    create table tenant_configuration_history (
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        section nvarchar(100) not null,
        change_reason nvarchar(300),
        new_json varchar(max) not null,
        previous_json varchar(max) not null,
        primary key (id)
    );

    create table tenants (
        is_active bit not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        phone nvarchar(32),
        tenant_code nvarchar(32) not null,
        time_zone_id nvarchar(64) not null,
        registration_number nvarchar(100),
        company_name nvarchar(200) not null,
        primary_email nvarchar(200) not null,
        legal_name nvarchar(250),
        address nvarchar(500),
        primary key (id)
    );

    create table user_roles (
        row_version bigint not null,
        id uniqueidentifier not null,
        role_id uniqueidentifier not null,
        tenant_id uniqueidentifier,
        user_id uniqueidentifier not null,
        primary key (id)
    );

    create table users (
        failed_login_attempts int not null,
        is_active bit not null,
        is_locked bit not null,
        must_change_password bit not null,
        created_at_utc datetimeoffset(7) not null,
        last_login_at_utc datetimeoffset(7),
        lockout_until_utc datetimeoffset(7),
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        employee_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier,
        updated_by_user_id uniqueidentifier,
        email nvarchar(200) not null,
        full_name nvarchar(200) not null,
        password_hash nvarchar(500) not null,
        primary key (id)
    );

    create table weekly_off_configurations (
        friday_off bit not null,
        monday_off bit not null,
        saturday_off bit not null,
        sunday_off bit not null,
        thursday_off bit not null,
        tuesday_off bit not null,
        wednesday_off bit not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        scope_entity_id uniqueidentifier,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        alternate_saturday_pattern nvarchar(32) not null check ((alternate_saturday_pattern in ('None','SecondAndFourth','OddSaturdays'))),
        scope_level nvarchar(32) not null check ((scope_level in ('Company','Branch','Department','Employee'))),
        primary key (id)
    );

    create index ix_announcement_targets_tenant_announcement 
       on announcement_targets (tenant_id, announcement_id);

    create index ix_announcements_tenant_published 
       on announcements (tenant_id, is_published, published_at_utc);

    create index ix_attendance_adjustments_record 
       on attendance_adjustments (tenant_id, attendance_record_id, approved_at_utc);

    create index ix_attendance_details_record_seq 
       on attendance_details (attendance_record_id, sequence_order);

    create index ix_attendance_tenant_date_status 
       on attendance_records (tenant_id, attendance_date, status);

    alter table attendance_records 
       add constraint UKsoysj14h7m56xo4s731e0ct6d unique (tenant_id, employee_id, attendance_date);

    create index ix_regularizations_tenant_created 
       on attendance_regularization_requests (tenant_id, created_at_utc);

    create index ix_regularizations_tenant_emp_created 
       on attendance_regularization_requests (tenant_id, employee_id, created_at_utc);

    create index ix_regularizations_tenant_status 
       on attendance_regularization_requests (tenant_id, status);

    create index ix_audit_logs_tenant_time 
       on audit_logs (tenant_id, timestamp_utc);

    create index ix_audit_logs_tenant_entity_time 
       on audit_logs (tenant_id, entity_name, timestamp_utc);

    create index ix_audit_logs_entity_time 
       on audit_logs (entity_name, timestamp_utc);

    create index ix_audit_logs_time 
       on audit_logs (timestamp_utc);

    alter table biometric_api_configurations 
       add constraint UKdw51dimydupn76ub3a4yk55hp unique (tenant_id, name);

    alter table biometric_machines 
       add constraint UKt7ve2wdlbmt3d32vxnmw3m0va unique (tenant_id, device_code);

    create index ix_bio_sync_logs_tenant_started 
       on biometric_sync_logs (tenant_id, started_at_utc);

    create index ix_bio_sync_logs_started_status 
       on biometric_sync_logs (started_at_utc, status);

    alter table branch_holiday_mappings 
       add constraint UKljkwp3pqmlf3yiuegsl4qbmtk unique (tenant_id, branch_id, holiday_calendar_id);

    create index ix_branch_shift_tenant_branch_active 
       on branch_shift_assignments (tenant_id, branch_id, is_active);

    create index ix_branch_shift_tenant_from 
       on branch_shift_assignments (tenant_id, effective_from);

    create index ix_branches_tenant_name 
       on branches (tenant_id, name);

    alter table branches 
       add constraint UK5tucotvtuox84ogti00xerwao unique (tenant_id, branch_code);

    create index ix_company_shift_tenant_active 
       on company_default_shift (tenant_id, is_active);

    create index ix_company_events_tenant_date 
       on company_events (tenant_id, event_date);

    alter table company_settings 
       add constraint ux_company_settings_tenant unique (tenant_id);

    create index ix_dept_shift_tenant_dept_active 
       on department_shift_assignments (tenant_id, department_id, is_active);

    create index ix_dept_shift_tenant_from 
       on department_shift_assignments (tenant_id, effective_from);

    create index ix_departments_tenant_name 
       on departments (tenant_id, name);

    alter table departments 
       add constraint UK6pemxu2q2c256m1uxg3ypj08v unique (tenant_id, code);

    create index ix_designations_tenant_level_title 
       on designations (tenant_id, grade_level, title);

    alter table designations 
       add constraint UK4dw4vgqmimwdskj03ddwhq94 unique (tenant_id, code);

    create index ix_emp_documents_tenant_employee_uploaded 
       on employee_documents (tenant_id, employee_id, uploaded_at_utc);

    create index ix_emp_documents_tenant_group 
       on employee_documents (tenant_id, document_group_id);

    create index ix_emp_employment_tenant_status 
       on employee_employment_details (tenant_id, employment_status);

    create index ix_emp_employment_tenant_joining 
       on employee_employment_details (tenant_id, joining_date);

    create index ix_emp_employment_tenant_exit 
       on employee_employment_details (tenant_id, exit_date);

    alter table employee_employment_details 
       add constraint UKg8megsoeug9fd0yq8xqe07icm unique (employee_id);

    alter table employee_holiday_assignments 
       add constraint UKc38ttjtob6ojcarje7ky6uron unique (tenant_id, employee_id, holiday_id);

    create index ix_leave_balances_tenant_year 
       on employee_leave_balances (tenant_id, leave_year);

    alter table employee_leave_balances 
       add constraint UK9sxuwmgyx96uqfuve9vqtmptu unique (tenant_id, employee_id, leave_type_id, leave_year);

    create index ix_emp_personal_tenant_employee 
       on employee_personal_details (tenant_id, employee_id);

    alter table employee_personal_details 
       add constraint UKto3dgp7umsi2croo7s1bibv70 unique (employee_id);

    create index ix_emp_reporting_history_tenant_employee 
       on employee_reporting_history (tenant_id, employee_id, effective_from);

    create index ix_emp_shift_tenant_emp_active 
       on employee_shift_assignments (tenant_id, employee_id, is_active);

    create index ix_emp_shift_tenant_from 
       on employee_shift_assignments (tenant_id, effective_from);

    create index ix_emp_status_history_tenant_employee 
       on employee_status_history (tenant_id, employee_id, effective_from);

    create index ix_employees_tenant_name 
       on employees (tenant_id, full_name);

    create index ix_employees_tenant_email 
       on employees (tenant_id, work_email);

    create index ix_employees_tenant_branch 
       on employees (tenant_id, branch_id);

    create index ix_employees_tenant_department 
       on employees (tenant_id, department_id);

    create index ix_employees_tenant_designation 
       on employees (tenant_id, designation_id);

    create index ix_employees_tenant_manager 
       on employees (tenant_id, reporting_manager_id);

    create index ix_employees_tenant_biometric 
       on employees (tenant_id, biometric_employee_code);

    alter table employees 
       add constraint ux_employees_tenant_code unique (tenant_id, employee_code);

    create index ix_holiday_calendars_tenant_year_active 
       on holiday_calendars (tenant_id, calendar_year, is_active);

    create index ix_holidays_tenant_calendar_date 
       on holidays (tenant_id, holiday_calendar_id, holiday_date);

    alter table late_arrival_escalations 
       add constraint UKfphtn9quq4ryscyir6p6assr9 unique (tenant_id, employee_id, year_month);

    create index ix_leave_apps_tenant_emp_status_dates 
       on leave_applications (tenant_id, employee_id, status, from_date, to_date);

    create index ix_leave_apps_tenant_applied 
       on leave_applications (tenant_id, applied_at_utc);

    create index ix_leave_apps_tenant_status 
       on leave_applications (tenant_id, status);

    create index ix_leave_apps_tenant_dates 
       on leave_applications (tenant_id, from_date, to_date);

    create index ix_leave_approvals_application 
       on leave_approvals (leave_application_id, decided_at_utc);

    create index ix_leave_policies_tenant_type 
       on leave_policies (tenant_id, leave_type_id);

    create index ix_leave_tx_tenant_emp_created 
       on leave_transactions (tenant_id, employee_id, created_at_utc);

    create index ix_leave_tx_tenant_created 
       on leave_transactions (tenant_id, created_at_utc);

    create index ix_leave_tx_tenant_emp_type_period 
       on leave_transactions (tenant_id, employee_id, leave_type_id, accrual_period);

    alter table leave_types 
       add constraint UKtg8rrixxb1rtyaywq4invww3j unique (tenant_id, code);

    create index ix_notification_recipients_tenant_user_created 
       on notification_recipients (tenant_id, user_id, in_app, created_at_utc);

    create index ix_notification_recipients_tenant_email 
       on notification_recipients (tenant_id, email_status);

    alter table notification_settings 
       add constraint UK1ta9u1ookv6ehdytyqpxnbc4m unique (tenant_id, event_type);

    create index ix_notifications_tenant_created 
       on notifications (tenant_id, created_at_utc);

    create index ix_org_hierarchy_tenant_branch_dept 
       on organization_hierarchy (tenant_id, branch_id, department_id);

    alter table payroll_runs 
       add constraint UKamfwcjdkei9jb311d96vy0t8i unique (tenant_id, payroll_year, payroll_month);

    alter table permissions 
       add constraint UK7lcb6glmvwlro3p2w2cewxtvd unique (code);

    create index ix_raw_punches_tenant_time 
       on raw_punch_logs (tenant_id, punch_timestamp_utc);

    create index ix_raw_punches_tenant_emp_time 
       on raw_punch_logs (tenant_id, employee_id, punch_timestamp_utc);

    alter table raw_punch_logs 
       add constraint UKpu4gwdtsym2vcg33lg8ho09yf unique (tenant_id, deduplication_hash);

    create index ix_refresh_tokens_user_revoked 
       on refresh_tokens (user_id, revoked_at_utc);

    alter table refresh_tokens 
       add constraint UKo2mlirhldriil2y7krapq4frt unique (token_hash);

    alter table role_permissions 
       add constraint UKt43p6aampim70fxxnkid1mibj unique (role_id, permission_id);

    create unique nonclustered index UKsuwu1b9alcy0oj4j3g6apo8a4 
       on roles (tenant_id, name) where tenant_id is not null and name is not null;

    alter table salary_structures 
       add constraint UK4bwgplpe2993i58odo4mh5lvm unique (tenant_id, code);

    create index ix_shift_history_tenant_created 
       on shift_assignment_history (tenant_id, created_at_utc);

    alter table shift_policies 
       add constraint UKb07il2tuvuxon9a0nrvqtoh8k unique (tenant_id, name);

    create index ix_rotation_slots_tenant_rotation 
       on shift_rotation_slots (tenant_id, rotation_id);

    alter table shift_rotation_slots 
       add constraint UKokx0itoaic8a9vqqlnintmd0e unique (rotation_id, slot_index);

    alter table shift_rotations 
       add constraint UKtpsxjhac2jglkn8sg40m8kb3i unique (tenant_id, code);

    create index ix_shifts_tenant_start 
       on shifts (tenant_id, start_time);

    alter table shifts 
       add constraint UK9y52mai2ur27qobujlh3e0b55 unique (tenant_id, code);

    create index ix_states_tenant_name 
       on states (tenant_id, name);

    alter table states 
       add constraint UKjp16y48v1h6wuqauy0sjay1v7 unique (tenant_id, code);

    create index ix_tenant_config_history_tenant_created 
       on tenant_configuration_history (tenant_id, created_at_utc);

    alter table tenants 
       add constraint UKr2h4deuvsyct6en1d7av037c7 unique (tenant_code);

    alter table user_roles 
       add constraint UKa9dydk3dj4qb8cvmjijqnrg5t unique (user_id, role_id);

    create index ix_users_tenant_name 
       on users (tenant_id, full_name);

    create index ix_users_tenant_employee 
       on users (tenant_id, employee_id);

    alter table users 
       add constraint UK6dotkott2kjsp8vw4d0m25fb7 unique (email);

    create index ix_weekly_off_tenant_scope 
       on weekly_off_configurations (tenant_id, scope_level, scope_entity_id);
