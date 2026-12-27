-- V8: Future-phase modules (payroll processing, recruitment, performance and goals, expenses, assets,
-- training, helpdesk, workforce planning, HR assistant), removal of the development-only biometric
-- simulator provider, the leave approval trail notification events and the payroll permission rename.
-- The five reserved payroll tables from V1 never had a write path; they are recreated with the full model.
drop table if exists payslips;
drop table if exists payroll_runs;
drop table if exists employee_salary_details;
drop table if exists salary_components;
drop table if exists salary_structures;

-- Tables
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
        constraint ux_salary_structures_code unique (tenant_id, code)
    );

create table salary_components (
        calculation_value numeric(14,4) not null,
        is_prorated boolean not null,
        sort_order integer not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        salary_structure_id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        base_component_code varchar(32),
        code varchar(32) not null,
        name varchar(120) not null,
        calculation enum ('Fixed','PercentOfComponent','PercentOfCtc','Remainder') not null,
        component_type enum ('Deduction','Earning') not null,
        primary key (id),
        constraint ux_salary_components_code unique (tenant_id, salary_structure_id, code)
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
        notes varchar(400),
        primary key (id),
        constraint ux_employee_salary_effective unique (tenant_id, employee_id, effective_from)
    );

create table payroll_runs (
        employee_count integer not null,
        payroll_month integer not null,
        payroll_year integer not null,
        period_end date not null,
        period_start date not null,
        total_deductions numeric(16,2) not null,
        total_gross numeric(16,2) not null,
        total_net numeric(16,2) not null,
        approved_at_utc timestamp(6) with time zone,
        calculated_at_utc timestamp(6) with time zone,
        created_at_utc timestamp(6) with time zone not null,
        disbursed_at_utc timestamp(6) with time zone,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        approved_by_user_id uuid,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        payment_reference varchar(120),
        notes varchar(500),
        status enum ('Approved','Calculated','Disbursed','Draft') not null,
        primary key (id),
        constraint ux_payroll_runs_period unique (tenant_id, payroll_year, payroll_month)
    );

create table payslips (
        deductions_amount numeric(14,2) not null,
        gross_amount numeric(14,2) not null,
        lop_days numeric(5,2) not null,
        monthly_ctc numeric(14,2) not null,
        net_amount numeric(14,2) not null,
        payable_days numeric(5,2) not null,
        period_days numeric(5,2) not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        employee_id uuid not null,
        id uuid not null,
        payroll_run_id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        employee_code varchar(40) not null,
        department_name varchar(150),
        designation_name varchar(150),
        salary_structure_name varchar(150) not null,
        employee_name varchar(200) not null,
        warnings varchar(1000),
        primary key (id),
        constraint ux_payslip_run_employee unique (tenant_id, payroll_run_id, employee_id)
    );

create table payslip_lines (
        amount numeric(14,2) not null,
        sort_order integer not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        payslip_id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        component_code varchar(32) not null,
        component_name varchar(120) not null,
        component_type enum ('Deduction','Earning') not null,
        primary key (id)
    );

create table payroll_settings (
        currency_code varchar(3) not null,
        exception_days_payable boolean not null,
        fixed_days_per_month integer not null,
        half_day_lop_fraction numeric(4,2) not null,
        unrecorded_days_payable boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        pay_day_basis enum ('CalendarDays','FixedDays') not null,
        primary key (id),
        constraint ux_payroll_settings_tenant unique (tenant_id)
    );

create table job_openings (
        positions integer not null,
        target_date date,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        branch_id uuid not null,
        created_by_user_id uuid,
        department_id uuid not null,
        designation_id uuid not null,
        hiring_manager_employee_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        code varchar(32) not null,
        title varchar(150) not null,
        description varchar(4000),
        employment_type enum ('Contract','FullTime','Intern','PartTime') not null,
        status enum ('Closed','Draft','Filled','OnHold','Open') not null,
        primary key (id),
        constraint ux_job_openings_code unique (tenant_id, code)
    );

create table candidates (
        experience_years numeric(4,1),
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        phone varchar(32),
        resume_content_type varchar(120),
        current_company varchar(150),
        email varchar(200) not null,
        full_name varchar(200) not null,
        resume_storage_key varchar(500),
        notes varchar(2000),
        resume_file_name varchar(255),
        source enum ('Agency','Campus','CareersSite','JobPortal','Other','Referral') not null,
        primary key (id),
        constraint ux_candidates_email unique (tenant_id, email)
    );

create table job_applications (
        applied_on date not null,
        offered_annual_ctc numeric(14,2),
        offered_joining_date date,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        candidate_id uuid not null,
        created_by_user_id uuid,
        hired_employee_id uuid,
        id uuid not null,
        job_opening_id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        rejection_reason varchar(500),
        offer_status enum ('Accepted','Declined','Extended','NotExtended') not null,
        stage enum ('Applied','Hired','Interview','Offer','Rejected','Screening','Withdrawn') not null,
        primary key (id),
        constraint ux_job_applications_candidate unique (tenant_id, job_opening_id, candidate_id)
    );

create table application_stage_changes (
        changed_at_utc timestamp(6) with time zone not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        changed_by_user_id uuid,
        created_by_user_id uuid,
        id uuid not null,
        job_application_id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        notes varchar(500),
        from_stage enum ('Applied','Hired','Interview','Offer','Rejected','Screening','Withdrawn'),
        to_stage enum ('Applied','Hired','Interview','Offer','Rejected','Screening','Withdrawn') not null,
        primary key (id)
    );

create table interviews (
        duration_minutes integer not null,
        rating integer,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        scheduled_at_utc timestamp(6) with time zone not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        interviewer_employee_id uuid not null,
        job_application_id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        round_name varchar(120) not null,
        location varchar(500),
        feedback varchar(4000),
        mode enum ('InPerson','Phone','Video') not null,
        result enum ('Failed','NoShow','Passed','Pending') not null,
        primary key (id)
    );

create table review_cycles (
        manager_review_due date not null,
        period_end date not null,
        period_start date not null,
        rating_scale_max integer not null,
        self_review_due date not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        name varchar(150) not null,
        status enum ('Active','Closed','Draft') not null,
        primary key (id)
    );

create table goals (
        progress_percent integer not null,
        target_date date,
        weight_percent integer not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        employee_id uuid not null,
        id uuid not null,
        review_cycle_id uuid,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        title varchar(200) not null,
        description varchar(2000),
        status enum ('Cancelled','Completed','InProgress','NotStarted') not null,
        primary key (id)
    );

create table performance_reviews (
        manager_rating integer,
        self_rating integer,
        created_at_utc timestamp(6) with time zone not null,
        manager_submitted_at_utc timestamp(6) with time zone,
        row_version bigint not null,
        self_submitted_at_utc timestamp(6) with time zone,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        employee_id uuid not null,
        id uuid not null,
        review_cycle_id uuid not null,
        reviewer_employee_id uuid,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        manager_comments varchar(4000),
        self_comments varchar(4000),
        status enum ('Completed','PendingManager','PendingSelf') not null,
        primary key (id),
        constraint ux_performance_reviews_cycle_employee unique (tenant_id, review_cycle_id, employee_id)
    );

create table expense_categories (
        claim_limit numeric(12,2),
        is_active boolean not null,
        requires_receipt boolean not null,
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
        constraint ux_expense_categories_code unique (tenant_id, code)
    );

create table expense_claims (
        currency_code varchar(3) not null,
        total_amount numeric(14,2) not null,
        created_at_utc timestamp(6) with time zone not null,
        finance_decided_at_utc timestamp(6) with time zone,
        manager_decided_at_utc timestamp(6) with time zone,
        reimbursed_at_utc timestamp(6) with time zone,
        row_version bigint not null,
        submitted_at_utc timestamp(6) with time zone,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        employee_id uuid not null,
        finance_decided_by_user_id uuid,
        id uuid not null,
        manager_decided_by_user_id uuid,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        payment_reference varchar(120),
        title varchar(200) not null,
        decision_comments varchar(500),
        status enum ('Approved','Cancelled','Draft','ManagerApproved','Reimbursed','Rejected','Submitted') not null,
        primary key (id)
    );

create table expense_items (
        amount numeric(12,2) not null,
        expense_date date not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        expense_category_id uuid not null,
        expense_claim_id uuid not null,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        receipt_content_type varchar(120),
        description varchar(500) not null,
        receipt_storage_key varchar(500),
        receipt_file_name varchar(255),
        primary key (id)
    );

create table asset_categories (
        is_active boolean not null,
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
        constraint ux_asset_categories_code unique (tenant_id, code)
    );

create table assets (
        purchase_cost numeric(14,2),
        purchase_date date,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        asset_category_id uuid not null,
        branch_id uuid,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        asset_tag varchar(64) not null,
        serial_number varchar(120),
        name varchar(150) not null,
        notes varchar(1000),
        asset_condition enum ('Damaged','Fair','Good','New') not null,
        status enum ('Assigned','Available','Lost','Retired','UnderRepair') not null,
        primary key (id),
        constraint ux_assets_tag unique (tenant_id, asset_tag)
    );

create table asset_assignments (
        assigned_on date not null,
        expected_return_on date,
        returned_on date,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        asset_id uuid not null,
        created_by_user_id uuid,
        employee_id uuid not null,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        notes varchar(500),
        condition_on_return enum ('Damaged','Fair','Good','New'),
        primary key (id)
    );

create table training_courses (
        duration_hours numeric(6,2) not null,
        is_active boolean not null,
        is_mandatory boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        code varchar(32) not null,
        category varchar(120),
        title varchar(200) not null,
        description varchar(4000),
        primary key (id),
        constraint ux_training_courses_code unique (tenant_id, code)
    );

create table training_sessions (
        capacity integer not null,
        created_at_utc timestamp(6) with time zone not null,
        ends_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        starts_at_utc timestamp(6) with time zone not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        training_course_id uuid not null,
        updated_by_user_id uuid,
        trainer varchar(200) not null,
        location varchar(500),
        delivery_mode enum ('Classroom','SelfPaced','Virtual') not null,
        status enum ('Cancelled','Completed','Scheduled') not null,
        primary key (id)
    );

create table training_enrollments (
        completed_on date,
        score numeric(5,2),
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        employee_id uuid not null,
        id uuid not null,
        tenant_id uuid not null,
        training_session_id uuid not null,
        updated_by_user_id uuid,
        feedback varchar(2000),
        status enum ('Attended','Cancelled','Completed','Enrolled','NoShow') not null,
        primary key (id),
        constraint ux_training_enrollments_session_employee unique (tenant_id, training_session_id, employee_id)
    );

create table helpdesk_categories (
        is_active boolean not null,
        sla_hours integer not null,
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
        constraint ux_helpdesk_categories_code unique (tenant_id, code)
    );

create table helpdesk_tickets (
        created_at_utc timestamp(6) with time zone not null,
        due_at_utc timestamp(6) with time zone not null,
        resolved_at_utc timestamp(6) with time zone,
        row_version bigint not null,
        ticket_number bigint not null,
        updated_at_utc timestamp(6) with time zone,
        assignee_user_id uuid,
        created_by_user_id uuid,
        helpdesk_category_id uuid not null,
        id uuid not null,
        requester_employee_id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        subject varchar(200) not null,
        description varchar(4000) not null,
        priority enum ('High','Low','Medium','Urgent') not null,
        status enum ('Closed','InProgress','Open','Resolved','WaitingOnEmployee') not null,
        primary key (id),
        constraint ux_helpdesk_tickets_number unique (tenant_id, ticket_number)
    );

create table helpdesk_comments (
        is_internal boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        posted_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        author_user_id uuid,
        created_by_user_id uuid,
        helpdesk_ticket_id uuid not null,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        body varchar(4000) not null,
        primary key (id)
    );

create table headcount_plans (
        budget_amount numeric(16,2),
        plan_year integer not null,
        planned_headcount integer not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        branch_id uuid,
        created_by_user_id uuid,
        department_id uuid not null,
        designation_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        notes varchar(1000),
        primary key (id)
    );

create table knowledge_articles (
        is_published boolean not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        category varchar(120),
        title varchar(200) not null,
        content varchar(8000) not null,
        primary key (id)
    );

create table assistant_exchanges (
        asked_at_utc timestamp(6) with time zone not null,
        created_at_utc timestamp(6) with time zone not null,
        row_version bigint not null,
        updated_at_utc timestamp(6) with time zone,
        created_by_user_id uuid,
        id uuid not null,
        tenant_id uuid not null,
        updated_by_user_id uuid,
        user_id uuid not null,
        source_article_ids varchar(2000),
        answer varchar(8000) not null,
        question varchar(8000) not null,
        mode enum ('Generative','KnowledgeSearch') not null,
        primary key (id)
    );

-- Indexes and candidate keys
create index ix_application_stage_changes 
       on application_stage_changes (tenant_id, job_application_id, changed_at_utc);
create index ix_asset_assignments_asset 
       on asset_assignments (tenant_id, asset_id, assigned_on);
create index ix_asset_assignments_employee 
       on asset_assignments (tenant_id, employee_id, returned_on);
create index ix_assets_status 
       on assets (tenant_id, status);
create index ix_assistant_exchanges_user 
       on assistant_exchanges (tenant_id, user_id, asked_at_utc);
create index ix_candidates_name 
       on candidates (tenant_id, full_name);
create index ix_employee_salary_employee 
       on employee_salary_details (tenant_id, employee_id, effective_from);
create index ix_expense_claims_employee 
       on expense_claims (tenant_id, employee_id, status);
create index ix_expense_claims_status 
       on expense_claims (tenant_id, status);
create index ix_expense_items_claim 
       on expense_items (tenant_id, expense_claim_id);
create index ix_goals_employee_cycle 
       on goals (tenant_id, employee_id, review_cycle_id);
create index ix_headcount_plans_year 
       on headcount_plans (tenant_id, plan_year, department_id);
create index ix_helpdesk_comments_ticket 
       on helpdesk_comments (tenant_id, helpdesk_ticket_id, posted_at_utc);
create index ix_helpdesk_tickets_requester 
       on helpdesk_tickets (tenant_id, requester_employee_id);
create index ix_helpdesk_tickets_status 
       on helpdesk_tickets (tenant_id, status, due_at_utc);
create index ix_interviews_application 
       on interviews (tenant_id, job_application_id);
create index ix_interviews_interviewer 
       on interviews (tenant_id, interviewer_employee_id, scheduled_at_utc);
create index ix_job_applications_opening_stage 
       on job_applications (tenant_id, job_opening_id, stage);
create index ix_job_openings_status 
       on job_openings (tenant_id, status);
create index ix_knowledge_articles_published 
       on knowledge_articles (tenant_id, is_published);
create index ix_payslip_lines_payslip 
       on payslip_lines (tenant_id, payslip_id, sort_order);
create index ix_payslips_employee 
       on payslips (tenant_id, employee_id);
create index ix_performance_reviews_reviewer 
       on performance_reviews (tenant_id, reviewer_employee_id, status);
create index ix_review_cycles_period 
       on review_cycles (tenant_id, period_start);
create index ix_salary_components_structure 
       on salary_components (tenant_id, salary_structure_id, sort_order);
create index ix_training_enrollments_employee 
       on training_enrollments (tenant_id, employee_id);
create index ix_training_sessions_start 
       on training_sessions (tenant_id, starts_at_utc);

-- Development simulator provider removed: keep any old rows but disable them.
update biometric_api_configurations set provider_type = 'GenericRest', is_enabled = false where provider_type = 'Simulator';
alter table biometric_api_configurations alter column provider_type enum ('GenericRest','WebhookPush') not null;
alter table notification_settings alter column event_type enum ('Announcement','ApplicationStageChanged','AssetAssigned','BiometricSyncFailed','ExpenseDecided','ExpenseSubmitted','GoalAssigned','HelpdeskTicketUpdated','HrUpdate','InterviewScheduled','LateArrivalLimitExceeded','LeaveApproved','LeaveCancelled','LeaveRejected','LeaveSubmitted','MissingPunch','PayslipPublished','RegularizationReviewed','RegularizationSubmitted','ReviewCycleLaunched','ReviewSubmitted','TrainingEnrollmentChanged') not null;

-- 'payroll.preview' became 'payroll.read'; renaming keeps every role grant.
update permissions set code = 'payroll.read', description = 'View payroll runs, payslips and payroll exports of all employees' where code = 'payroll.preview';
