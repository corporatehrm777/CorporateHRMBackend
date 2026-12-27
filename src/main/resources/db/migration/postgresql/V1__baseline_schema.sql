-- Baseline schema generated from the JPA model by SchemaExportTool (test scope).
-- Do not edit: add new versioned migrations for every schema change.

    create table announcement_targets (
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        announcement_id uuid not null,
        created_by_user_id uuid,
        id uuid not null,
        target_entity_id uuid,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        target_type varchar(24) not null check ((target_type in ('Company','Branch','Department','Designation','Employee'))),
        primary key (id)
    );

    create table announcements (
        is_published boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        expires_at_utc timestamp(6) with time zone,
        published_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        published_by_user_id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        priority varchar(24) not null check ((priority in ('Normal','Important','Urgent'))),
        title varchar(200) not null,
        body varchar(4000) not null,
        primary key (id)
    );

    create table attendance_adjustments (
        approved_at_utc timestamp(6) with time zone not null,
        corrected_first_in_utc timestamp(6) with time zone,
        corrected_last_out_utc timestamp(6) with time zone,
        created_at_utc timestamp(6) with time zone not null,
        original_first_in_utc timestamp(6) with time zone,
        original_last_out_utc timestamp(6) with time zone,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        adjusted_by_user_id uuid not null,
        attendance_record_id uuid not null,
        created_by_user_id uuid,
        id uuid not null,
        regularization_request_id uuid,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        corrected_status varchar(32) not null check ((corrected_status in ('Present','Absent','HalfDay','WeeklyOff','Holiday','Leave','WorkFromHome','OnDuty','MissingPunch','AttendanceException'))),
        original_status varchar(32) not null check ((original_status in ('Present','Absent','HalfDay','WeeklyOff','Holiday','Leave','WorkFromHome','OnDuty','MissingPunch','AttendanceException'))),
        adjustment_reason varchar(500) not null,
        primary key (id)
    );

    create table attendance_details (
        duration_minutes integer not null,
        sequence_order integer not null,
        created_at_utc timestamp(6) with time zone not null,
        end_utc timestamp(6) with time zone,
        row_version bigint not null,
        start_utc timestamp(6) with time zone not null,
        updated_at_utc timestamp(6) with time zone,
        attendance_record_id uuid not null,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        interval_type varchar(24) not null check ((interval_type in ('Work','Break','Invalid'))),
        notes varchar(300),
        primary key (id)
    );

    create table attendance_records (
        attendance_date date not null,
        break_minutes integer not null,
        early_departure_minutes integer not null,
        gross_minutes integer not null,
        has_configuration_exception boolean not null,
        has_invalid_sequence boolean not null,
        has_missing_punch boolean not null,
        is_early_departure boolean not null,
        is_finalized boolean not null,
        is_late_arrival boolean not null,
        late_minutes integer not null,
        net_working_minutes integer not null,
        overtime_minutes integer not null,
        created_at_utc timestamp(6) with time zone not null,
        finalized_at_utc timestamp(6) with time zone,
        first_punch_in_utc timestamp(6) with time zone,
        last_punch_out_utc timestamp(6) with time zone,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        employee_id uuid not null,
        id uuid not null,
        shift_id uuid,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        status varchar(32) not null check ((status in ('Present','Absent','HalfDay','WeeklyOff','Holiday','Leave','WorkFromHome','OnDuty','MissingPunch','AttendanceException'))),
        shift_name_snapshot varchar(150),
        exception_notes varchar(500),
        primary key (id),
        unique (tenant_id, employee_id, attendance_date)
    );

    create table attendance_regularization_requests (
        attendance_date date not null,
        created_at_utc timestamp(6) with time zone not null,
        existing_first_in_utc timestamp(6) with time zone,
        existing_last_out_utc timestamp(6) with time zone,
        hr_reviewed_at_utc timestamp(6) with time zone,
        manager_reviewed_at_utc timestamp(6) with time zone,
        requested_in_utc timestamp(6) with time zone not null,
        requested_out_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        attendance_record_id uuid,
        created_by_user_id uuid,
        employee_id uuid not null,
        hr_reviewer_id uuid,
        id uuid not null,
        manager_reviewer_id uuid,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        requested_status varchar(32) not null check ((requested_status in ('Present','Absent','HalfDay','WeeklyOff','Holiday','Leave','WorkFromHome','OnDuty','MissingPunch','AttendanceException'))),
        status varchar(32) not null check ((status in ('Pending','ManagerApproved','Approved','Rejected','Cancelled'))),
        supporting_document_content_type varchar(128),
        supporting_document_name varchar(260),
        supporting_document_storage_key varchar(400),
        reviewer_comment varchar(500),
        reason varchar(600) not null,
        primary key (id)
    );

    create table audit_logs (
        row_version bigint not null,
        timestamp_utc timestamp(6) with time zone not null,
        actor_user_id uuid,
        id uuid not null,
        tenant_id uuid,
        action varchar(50) not null,
        correlation_id varchar(100),
        entity_id varchar(100) not null,
        entity_name varchar(100) not null,
        actor_email varchar(200),
        new_values_json text,
        old_values_json text,
        primary key (id)
    );

    create table biometric_api_configurations (
        is_enabled boolean not null,
        sync_interval_minutes integer,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        auth_type varchar(32) not null check ((auth_type in ('None','ApiKeyHeader','BearerToken','Basic'))),
        provider_type varchar(32) not null check ((provider_type in ('GenericRest','WebhookPush','Simulator'))),
        device_time_zone varchar(64),
        api_key_header_name varchar(100),
        name varchar(150) not null,
        base_url varchar(500),
        encrypted_credentials varchar(4000),
        field_mapping_json varchar(4000),
        primary key (id),
        unique (tenant_id, name)
    );

    create table biometric_machines (
        is_active boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        last_successful_sync_utc timestamp(6) with time zone,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        webhook_last_used_at_utc timestamp(6) with time zone,
        webhook_secret_created_at_utc timestamp(6) with time zone,
        api_configuration_id uuid not null,
        branch_id uuid not null,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        device_code varchar(64) not null,
        ip_address varchar(64),
        serial_number varchar(100),
        location_label varchar(150),
        machine_name varchar(150) not null,
        webhook_secret_encrypted varchar(500),
        primary key (id),
        unique (tenant_id, device_code)
    );

    create table biometric_sync_logs (
        duplicates_skipped integer not null,
        range_from_date date,
        range_to_date date,
        records_inserted integer not null,
        records_retrieved integer not null,
        rejected_count integer not null,
        retry_count integer not null,
        unmapped_count integer not null,
        completed_at_utc timestamp(6) with time zone,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        started_at_utc timestamp(6) with time zone not null,
        updated_at_utc timestamp(6) with time zone,
        api_configuration_id uuid not null,
        biometric_machine_id uuid,
        created_by_user_id uuid,
        id uuid not null,
        parent_sync_log_id uuid,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        status varchar(24) not null check ((status in ('Success','PartialFailure','Failed'))),
        trigger_mode varchar(24) not null check ((trigger_mode in ('Scheduled','Manual','Webhook','Retry','Import'))),
        error_message varchar(1000),
        primary key (id)
    );

    create table branch_holiday_mappings (
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        branch_id uuid not null,
        created_by_user_id uuid,
        holiday_calendar_id uuid not null,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        primary key (id),
        unique (tenant_id, branch_id, holiday_calendar_id)
    );

    create table branch_shift_assignments (
        effective_from date not null,
        effective_to date,
        is_active boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        branch_id uuid not null,
        created_by_user_id uuid,
        id uuid not null,
        rotation_id uuid,
        shift_id uuid,
        shift_policy_id uuid,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        primary key (id)
    );

    create table branches (
        is_active boolean not null,
        is_headquarters boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        state_id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        postal_code varchar(24),
        branch_code varchar(32) not null,
        phone varchar(32),
        city varchar(100) not null,
        name varchar(150) not null,
        address varchar(400),
        primary key (id),
        unique (tenant_id, branch_code)
    );

    create table company_default_shift (
        effective_from date not null,
        effective_to date,
        is_active boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        rotation_id uuid,
        shift_id uuid,
        shift_policy_id uuid,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        primary key (id)
    );

    create table company_events (
        event_date date not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        branch_id uuid,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        category varchar(64),
        location varchar(200),
        title varchar(200) not null,
        description varchar(1500),
        primary key (id)
    );

    create table company_settings (
        attendance_auto_sync_interval_minutes integer not null,
        duplicate_punch_window_seconds integer not null,
        enable_birthday_visibility boolean not null,
        enable_email_notifications boolean not null,
        enable_work_anniversary_visibility boolean not null,
        max_optional_holidays_per_year integer not null,
        monthly_late_arrival_limit integer not null,
        require_hr_approval_for_leave boolean not null,
        require_hr_approval_for_regularization boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        late_escalation varchar(32) not null check ((late_escalation in ('None','NotifyManager','NotifyManagerAndHr'))),
        default_time_zone_id varchar(64) not null,
        primary key (id),
        constraint ux_company_settings_tenant unique (tenant_id)
    );

    create table department_shift_assignments (
        effective_from date not null,
        effective_to date,
        is_active boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        department_id uuid not null,
        id uuid not null,
        rotation_id uuid,
        shift_id uuid,
        shift_policy_id uuid,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        primary key (id)
    );

    create table departments (
        is_active boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        head_employee_id uuid,
        id uuid not null,
        parent_department_id uuid,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        code varchar(32) not null,
        name varchar(150) not null,
        description varchar(400),
        primary key (id),
        unique (tenant_id, code)
    );

    create table designations (
        grade_level integer not null,
        is_active boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        code varchar(32) not null,
        title varchar(150) not null,
        description varchar(400),
        primary key (id),
        unique (tenant_id, code)
    );

    create table employee_documents (
        is_confidential boolean not null,
        is_current boolean not null,
        version integer not null,
        archived_at_utc timestamp(6) with time zone,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        size_bytes bigint not null,
        updated_at_utc timestamp(6) with time zone,
        uploaded_at_utc timestamp(6) with time zone not null,
        created_by_user_id uuid,
        document_group_id uuid not null,
        employee_id uuid not null,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        uploaded_by_user_id uuid not null,
        category varchar(40) not null check ((category in ('Identity','Contract','OfferLetter','Tax','Certification','ExitClearance','Other'))),
        content_type varchar(120) not null,
        title varchar(200) not null,
        file_name varchar(260) not null,
        version_notes varchar(300),
        storage_key varchar(500) not null,
        primary key (id)
    );

    create table employee_employment_details (
        exit_date date,
        is_exit_cleared boolean not null,
        joining_date date not null,
        last_working_day date,
        probation_end_date date,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        employee_id uuid not null unique,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        employment_status varchar(32) not null check ((employment_status in ('Active','OnNotice','Resigned','Terminated','Inactive'))),
        employment_type varchar(32) not null check ((employment_type in ('FullTime','PartTime','Contract','Intern'))),
        probation_status varchar(32) not null check ((probation_status in ('OnProbation','Confirmed','Extended'))),
        resignation_reason varchar(500),
        exit_clearance_notes varchar(1000),
        primary key (id)
    );

    create table employee_holiday_assignments (
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        selected_at_utc timestamp(6) with time zone not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        employee_id uuid not null,
        holiday_id uuid not null,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        primary key (id),
        unique (tenant_id, employee_id, holiday_id)
    );

    create table employee_leave_balances (
        accrued numeric(6,2) not null,
        adjusted numeric(6,2) not null,
        leave_year integer not null,
        opening_balance numeric(6,2) not null,
        pending numeric(6,2) not null,
        used numeric(6,2) not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        employee_id uuid not null,
        id uuid not null,
        leave_type_id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        primary key (id),
        unique (tenant_id, employee_id, leave_type_id, leave_year)
    );

    create table employee_personal_details (
        date_of_birth date,
        show_anniversary_to_peers boolean not null,
        show_birthday_to_peers boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        employee_id uuid not null unique,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        contact_number varchar(32),
        emergency_contact_phone varchar(32),
        emergency_contact_relation varchar(60),
        emergency_contact_name varchar(150),
        personal_email varchar(200),
        address varchar(500),
        primary key (id)
    );

    create table employee_reporting_history (
        effective_from date not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        employee_id uuid not null,
        id uuid not null,
        new_manager_id uuid,
        previous_manager_id uuid,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        reason varchar(400),
        primary key (id)
    );

    create table employee_salary_details (
        annual_ctc numeric(14,2) not null,
        effective_from date not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        employee_id uuid not null,
        id uuid not null,
        salary_structure_id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        primary key (id)
    );

    create table employee_shift_assignments (
        effective_from date not null,
        effective_to date,
        is_active boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        employee_id uuid not null,
        id uuid not null,
        rotation_id uuid,
        shift_id uuid,
        shift_policy_id uuid,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        primary key (id)
    );

    create table employee_status_history (
        effective_from date not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        employee_id uuid not null,
        id uuid not null,
        new_branch_id uuid,
        new_department_id uuid,
        previous_branch_id uuid,
        previous_department_id uuid,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        new_status varchar(32) not null check ((new_status in ('Active','OnNotice','Resigned','Terminated','Inactive'))),
        previous_status varchar(32) not null check ((previous_status in ('Active','OnNotice','Resigned','Terminated','Inactive'))),
        reason varchar(400),
        primary key (id)
    );

    create table employees (
        attendance_processing_enabled boolean not null,
        is_deleted boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        branch_id uuid not null,
        created_by_user_id uuid,
        department_id uuid not null,
        designation_id uuid not null,
        id uuid not null,
        reporting_manager_id uuid,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        employee_code varchar(32) not null,
        biometric_employee_code varchar(64),
        full_name varchar(200) not null,
        work_email varchar(200) not null,
        primary key (id),
        constraint ux_employees_tenant_code unique (tenant_id, employee_code)
    );

    create table holiday_calendars (
        calendar_year integer not null,
        is_active boolean not null,
        is_default boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        state_id uuid,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        scope_type varchar(24) not null check ((scope_type in ('CompanyWide','StateWise','BranchWise'))),
        name varchar(150) not null,
        primary key (id)
    );

    create table holidays (
        holiday_date date not null,
        is_optional boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        holiday_calendar_id uuid not null,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        name varchar(150) not null,
        description varchar(400),
        primary key (id)
    );

    create table late_arrival_escalations (
        late_count integer not null,
        monthly_limit integer not null,
        year_month varchar(7) not null,
        created_at_utc timestamp(6) with time zone not null,
        escalated_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        employee_id uuid not null,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        primary key (id),
        unique (tenant_id, employee_id, year_month)
    );

    create table leave_applications (
        counts_holidays boolean not null,
        counts_weekly_offs boolean not null,
        from_date date not null,
        is_half_day boolean not null,
        to_date date not null,
        total_days numeric(5,2) not null,
        applied_at_utc timestamp(6) with time zone not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        employee_id uuid not null,
        id uuid not null,
        leave_type_id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        status varchar(32) not null check ((status in ('PendingManager','PendingHr','Approved','Rejected','Cancelled'))),
        supporting_document_name varchar(260),
        reason varchar(600) not null,
        primary key (id)
    );

    create table leave_approvals (
        approval_level integer not null,
        created_at_utc timestamp(6) with time zone not null,
        decided_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        approver_user_id uuid not null,
        created_by_user_id uuid,
        id uuid not null,
        leave_application_id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        decision varchar(24) not null check ((decision in ('Approved','Rejected'))),
        comments varchar(500),
        primary key (id)
    );

    create table leave_policies (
        allow_cancellation_after_approval boolean not null,
        allow_half_day boolean not null,
        allow_negative_balance boolean not null,
        annual_entitlement numeric(5,2) not null,
        count_holidays_as_leave boolean not null,
        count_weekly_offs_as_leave boolean not null,
        max_carry_forward numeric(5,2) not null,
        min_notice_days integer not null,
        require_confirmed_probation boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        leave_type_id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        accrual_frequency varchar(24) not null check ((accrual_frequency in ('Annual','Monthly'))),
        applicable_employment_type varchar(24) check ((applicable_employment_type in ('FullTime','PartTime','Contract','Intern'))),
        approval_levels varchar(24) check ((approval_levels in ('ManagerOnly','ManagerThenHr','HrOnly'))),
        name varchar(150) not null,
        primary key (id)
    );

    create table leave_transactions (
        balance_after numeric(6,2) not null,
        days numeric(6,2) not null,
        accrual_period varchar(7),
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        employee_id uuid not null,
        id uuid not null,
        leave_application_id uuid,
        leave_type_id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        transaction_type varchar(32) not null check ((transaction_type in ('Accrual','CarryForward','Hold','Debit','ReleaseHold','Reversal','ManualAdjustment'))),
        notes varchar(400),
        primary key (id)
    );

    create table leave_types (
        is_active boolean not null,
        is_paid boolean not null,
        requires_document boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        code varchar(32) not null,
        name varchar(120) not null,
        primary key (id),
        unique (tenant_id, code)
    );

    create table notification_recipients (
        in_app boolean not null,
        is_read boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        email_attempted_at_utc timestamp(6) with time zone,
        read_at_utc timestamp(6) with time zone,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        email_status varchar(16) not null check ((email_status in ('NotRequested','Pending','Sent','Failed'))),
        id uuid not null,
        notification_id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        user_id uuid not null,
        email_error varchar(500),
        primary key (id)
    );

    create table notification_settings (
        email_enabled boolean not null,
        in_app_enabled boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        event_type varchar(48) not null check ((event_type in ('LeaveSubmitted','LeaveApproved','LeaveRejected','LeaveCancelled','RegularizationSubmitted','RegularizationReviewed','MissingPunch','LateArrivalLimitExceeded','Announcement','HrUpdate','BiometricSyncFailed'))),
        primary key (id),
        unique (tenant_id, event_type)
    );

    create table notifications (
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        event_type varchar(64) not null,
        reference_entity varchar(64),
        reference_id varchar(64),
        title varchar(200) not null,
        message varchar(1000) not null,
        primary key (id)
    );

    create table organization_hierarchy (
        effective_from date not null,
        effective_to date,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        branch_id uuid not null,
        created_by_user_id uuid,
        department_id uuid not null,
        id uuid not null,
        manager_employee_id uuid,
        parent_node_id uuid,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        primary key (id)
    );

    create table payroll_runs (
        payroll_month integer not null,
        payroll_year integer not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        status varchar(24) not null check ((status in ('Draft','Calculated','Approved','Disbursed'))),
        primary key (id),
        unique (tenant_id, payroll_year, payroll_month)
    );

    create table payslips (
        deductions_amount numeric(14,2) not null,
        gross_amount numeric(14,2) not null,
        net_amount numeric(14,2) not null,
        payable_days numeric(5,2) not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        employee_id uuid not null,
        id uuid not null,
        payroll_run_id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        primary key (id)
    );

    create table permissions (
        row_version bigint not null,
        id uuid not null,
        module varchar(80) not null,
        code varchar(120) not null unique,
        description varchar(300),
        primary key (id)
    );

    create table platform_settings (
        lockout_minutes integer not null,
        max_failed_logins integer not null,
        password_max_length integer not null,
        password_min_length integer not null,
        password_require_digit boolean not null,
        password_require_lowercase boolean not null,
        password_require_special boolean not null,
        password_require_uppercase boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        updated_by_user_id uuid,
        default_country varchar(64) not null,
        default_time_zone_id varchar(64) not null,
        primary key (id)
    );

    create table raw_punch_logs (
        is_valid_sequence boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        punch_local_time timestamp(6) not null,
        punch_timestamp_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        batch_sync_log_id uuid,
        biometric_machine_id uuid,
        created_by_user_id uuid,
        employee_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        event_type varchar(24) not null check ((event_type in ('In','Out','BreakOut','BreakIn'))),
        biometric_employee_code varchar(64) not null,
        source varchar(64) not null,
        deduplication_hash varchar(128) not null,
        validation_message varchar(400),
        primary key (id),
        unique (tenant_id, deduplication_hash)
    );

    create table refresh_tokens (
        created_at_utc timestamp(6) with time zone not null,
        expires_at_utc timestamp(6) with time zone not null,
        revoked_at_utc timestamp(6) with time zone,
        row_version bigint not null,
        id uuid not null,
        tenant_id uuid,
        user_id uuid not null,
        replaced_by_token_hash varchar(200),
        token_hash varchar(200) not null unique,
        primary key (id)
    );

    create table role_permissions (
        row_version bigint not null,
        id uuid not null,
        permission_id uuid not null,
        role_id uuid not null,
        primary key (id),
        unique (role_id, permission_id)
    );

    create table roles (
        is_system_role boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid,
        updated_by_user_id uuid,
        name varchar(100) not null,
        description varchar(300),
        primary key (id),
        unique (tenant_id, name)
    );

    create table salary_components (
        percentage_of_ctc numeric(5,2),
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        salary_structure_id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        component_type varchar(24) not null check ((component_type in ('Earning','Deduction'))),
        code varchar(32) not null,
        name varchar(120) not null,
        primary key (id)
    );

    create table salary_structures (
        is_active boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        code varchar(32) not null,
        name varchar(150) not null,
        description varchar(400),
        primary key (id),
        unique (tenant_id, code)
    );

    create table shift_assignment_history (
        effective_from date not null,
        effective_to date,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        employee_id uuid,
        id uuid not null,
        rotation_id uuid,
        shift_id uuid,
        target_entity_id uuid,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        assignment_level varchar(32) not null check ((assignment_level in ('Company','Branch','Department','Employee'))),
        action varchar(64) not null,
        primary key (id)
    );

    create table shift_policies (
        absent_below_hours numeric(5,2),
        allow_multiple_breaks boolean not null,
        deduct_break_if_no_break_punch boolean not null,
        early_departure_grace_minutes integer not null,
        early_half_day_after_minutes integer,
        early_punch_window_minutes integer not null,
        full_day_min_hours numeric(5,2),
        grace_period_minutes integer,
        half_day_min_hours numeric(5,2),
        is_default boolean not null,
        late_half_day_after_minutes integer,
        max_shift_span_hours integer not null,
        monthly_late_limit integer,
        overtime_threshold_hours numeric(5,2),
        punches_override_non_working_day boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        short_day_status varchar(32) not null check ((short_day_status in ('HalfDay','Absent','AttendanceException'))),
        name varchar(150) not null,
        primary key (id),
        unique (tenant_id, name)
    );

    create table shift_rotation_slots (
        slot_index integer not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        rotation_id uuid not null,
        shift_id uuid,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        primary key (id),
        unique (rotation_id, slot_index)
    );

    create table shift_rotations (
        anchor_date date not null,
        is_active boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        code varchar(32) not null,
        name varchar(150) not null,
        primary key (id),
        unique (tenant_id, code)
    );

    create table shifts (
        break_duration_minutes integer not null,
        end_time time(0) not null,
        expected_working_hours numeric(5,2) not null,
        grace_period_minutes integer not null,
        is_active boolean not null,
        is_overnight boolean not null,
        min_hours_absent_threshold numeric(5,2) not null,
        min_hours_full_day numeric(5,2) not null,
        min_hours_half_day numeric(5,2) not null,
        start_time time(0) not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        code varchar(32) not null,
        name varchar(150) not null,
        primary key (id),
        unique (tenant_id, code)
    );

    create table states (
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        code varchar(16) not null,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        country varchar(80) not null,
        name varchar(120) not null,
        primary key (id),
        unique (tenant_id, code)
    );

    create table tenant_configuration_history (
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        section varchar(100) not null,
        change_reason varchar(300),
        new_json text not null,
        previous_json text not null,
        primary key (id)
    );

    create table tenants (
        is_active boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        updated_by_user_id uuid,
        phone varchar(32),
        tenant_code varchar(32) not null unique,
        time_zone_id varchar(64) not null,
        registration_number varchar(100),
        company_name varchar(200) not null,
        primary_email varchar(200) not null,
        legal_name varchar(250),
        address varchar(500),
        primary key (id)
    );

    create table user_roles (
        row_version bigint not null,
        id uuid not null,
        role_id uuid not null,
        tenant_id uuid,
        user_id uuid not null,
        primary key (id),
        unique (user_id, role_id)
    );

    create table users (
        failed_login_attempts integer not null,
        is_active boolean not null,
        is_locked boolean not null,
        must_change_password boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        last_login_at_utc timestamp(6) with time zone,
        lockout_until_utc timestamp(6) with time zone,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        employee_id uuid,
        id uuid not null,
        tenant_id uuid,
        updated_by_user_id uuid,
        email varchar(200) not null unique,
        full_name varchar(200) not null,
        password_hash varchar(500) not null,
        primary key (id)
    );

    create table weekly_off_configurations (
        friday_off boolean not null,
        monday_off boolean not null,
        saturday_off boolean not null,
        sunday_off boolean not null,
        thursday_off boolean not null,
        tuesday_off boolean not null,
        wednesday_off boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        scope_entity_id uuid,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        alternate_saturday_pattern varchar(32) not null check ((alternate_saturday_pattern in ('None','SecondAndFourth','OddSaturdays'))),
        scope_level varchar(32) not null check ((scope_level in ('Company','Branch','Department','Employee'))),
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

    create index ix_bio_sync_logs_tenant_started 
       on biometric_sync_logs (tenant_id, started_at_utc);

    create index ix_bio_sync_logs_started_status 
       on biometric_sync_logs (started_at_utc, status);

    create index ix_branch_shift_tenant_branch_active 
       on branch_shift_assignments (tenant_id, branch_id, is_active);

    create index ix_branch_shift_tenant_from 
       on branch_shift_assignments (tenant_id, effective_from);

    create index ix_branches_tenant_name 
       on branches (tenant_id, name);

    create index ix_company_shift_tenant_active 
       on company_default_shift (tenant_id, is_active);

    create index ix_company_events_tenant_date 
       on company_events (tenant_id, event_date);

    create index ix_dept_shift_tenant_dept_active 
       on department_shift_assignments (tenant_id, department_id, is_active);

    create index ix_dept_shift_tenant_from 
       on department_shift_assignments (tenant_id, effective_from);

    create index ix_departments_tenant_name 
       on departments (tenant_id, name);

    create index ix_designations_tenant_level_title 
       on designations (tenant_id, grade_level, title);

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

    create index ix_leave_balances_tenant_year 
       on employee_leave_balances (tenant_id, leave_year);

    create index ix_emp_personal_tenant_employee 
       on employee_personal_details (tenant_id, employee_id);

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

    create index ix_holiday_calendars_tenant_year_active 
       on holiday_calendars (tenant_id, calendar_year, is_active);

    create index ix_holidays_tenant_calendar_date 
       on holidays (tenant_id, holiday_calendar_id, holiday_date);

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

    create index ix_notification_recipients_tenant_user_created 
       on notification_recipients (tenant_id, user_id, in_app, created_at_utc);

    create index ix_notification_recipients_tenant_email 
       on notification_recipients (tenant_id, email_status);

    create index ix_notifications_tenant_created 
       on notifications (tenant_id, created_at_utc);

    create index ix_org_hierarchy_tenant_branch_dept 
       on organization_hierarchy (tenant_id, branch_id, department_id);

    create index ix_raw_punches_tenant_time 
       on raw_punch_logs (tenant_id, punch_timestamp_utc);

    create index ix_raw_punches_tenant_emp_time 
       on raw_punch_logs (tenant_id, employee_id, punch_timestamp_utc);

    create index ix_refresh_tokens_user_revoked 
       on refresh_tokens (user_id, revoked_at_utc);

    create index ix_shift_history_tenant_created 
       on shift_assignment_history (tenant_id, created_at_utc);

    create index ix_rotation_slots_tenant_rotation 
       on shift_rotation_slots (tenant_id, rotation_id);

    create index ix_shifts_tenant_start 
       on shifts (tenant_id, start_time);

    create index ix_states_tenant_name 
       on states (tenant_id, name);

    create index ix_tenant_config_history_tenant_created 
       on tenant_configuration_history (tenant_id, created_at_utc);

    create index ix_users_tenant_name 
       on users (tenant_id, full_name);

    create index ix_users_tenant_employee 
       on users (tenant_id, employee_id);

    create index ix_weekly_off_tenant_scope 
       on weekly_off_configurations (tenant_id, scope_level, scope_entity_id);
