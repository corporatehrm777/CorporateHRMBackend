-- V8: Future-phase modules (payroll processing, recruitment, performance and goals, expenses, assets,
-- training, helpdesk, workforce planning, HR assistant), removal of the development-only biometric
-- simulator provider, the leave approval trail notification events and the payroll permission rename.
-- The five reserved payroll tables from V1 never had a write path; they are recreated with the full model.
if exists (select 1 from salary_structures) or exists (select 1 from salary_components) or exists (select 1 from employee_salary_details) or exists (select 1 from payroll_runs) or exists (select 1 from payslips)
    throw 50008, 'V8 recreates the reserved payroll tables, but they contain rows. Migrate them manually first.', 1;
drop table payslips;
drop table payroll_runs;
drop table employee_salary_details;
drop table salary_components;
drop table salary_structures;

-- Tables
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

create table salary_components (
        calculation_value numeric(14,4) not null,
        is_prorated bit not null,
        sort_order int not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        salary_structure_id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        component_type nvarchar(24) not null check ((component_type in ('Earning','Deduction'))),
        base_component_code nvarchar(32),
        calculation nvarchar(32) not null check ((calculation in ('Fixed','PercentOfCtc','PercentOfComponent','Remainder'))),
        code nvarchar(32) not null,
        name nvarchar(120) not null,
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
        notes nvarchar(400),
        primary key (id)
    );

create table payroll_runs (
        employee_count int not null,
        payroll_month int not null,
        payroll_year int not null,
        period_end date not null,
        period_start date not null,
        total_deductions numeric(16,2) not null,
        total_gross numeric(16,2) not null,
        total_net numeric(16,2) not null,
        approved_at_utc datetimeoffset(7),
        calculated_at_utc datetimeoffset(7),
        created_at_utc datetimeoffset(7) not null,
        disbursed_at_utc datetimeoffset(7),
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        approved_by_user_id uniqueidentifier,
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        status nvarchar(24) not null check ((status in ('Draft','Calculated','Approved','Disbursed'))),
        payment_reference nvarchar(120),
        notes nvarchar(500),
        primary key (id)
    );

create table payslips (
        deductions_amount numeric(14,2) not null,
        gross_amount numeric(14,2) not null,
        lop_days numeric(5,2) not null,
        monthly_ctc numeric(14,2) not null,
        net_amount numeric(14,2) not null,
        payable_days numeric(5,2) not null,
        period_days numeric(5,2) not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        employee_id uniqueidentifier not null,
        id uniqueidentifier not null,
        payroll_run_id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        employee_code nvarchar(40) not null,
        department_name nvarchar(150),
        designation_name nvarchar(150),
        salary_structure_name nvarchar(150) not null,
        employee_name nvarchar(200) not null,
        warnings nvarchar(1000),
        primary key (id)
    );

create table payslip_lines (
        amount numeric(14,2) not null,
        sort_order int not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        payslip_id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        component_type nvarchar(24) not null check ((component_type in ('Earning','Deduction'))),
        component_code nvarchar(32) not null,
        component_name nvarchar(120) not null,
        primary key (id)
    );

create table payroll_settings (
        currency_code nvarchar(3) not null,
        exception_days_payable bit not null,
        fixed_days_per_month int not null,
        half_day_lop_fraction numeric(4,2) not null,
        unrecorded_days_payable bit not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        pay_day_basis nvarchar(24) not null check ((pay_day_basis in ('CalendarDays','FixedDays'))),
        primary key (id)
    );

create table job_openings (
        positions int not null,
        target_date date,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        branch_id uniqueidentifier not null,
        created_by_user_id uniqueidentifier,
        department_id uniqueidentifier not null,
        designation_id uniqueidentifier not null,
        hiring_manager_employee_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        employment_type nvarchar(24) not null check ((employment_type in ('FullTime','PartTime','Contract','Intern'))),
        status nvarchar(24) not null check ((status in ('Draft','Open','OnHold','Closed','Filled'))),
        code nvarchar(32) not null,
        title nvarchar(150) not null,
        description nvarchar(4000),
        primary key (id)
    );

create table candidates (
        experience_years numeric(4,1),
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        source nvarchar(24) not null check ((source in ('Referral','JobPortal','CareersSite','Agency','Campus','Other'))),
        phone nvarchar(32),
        resume_content_type nvarchar(120),
        current_company nvarchar(150),
        email nvarchar(200) not null,
        full_name nvarchar(200) not null,
        resume_storage_key nvarchar(500),
        notes nvarchar(2000),
        resume_file_name nvarchar(255),
        primary key (id)
    );

create table job_applications (
        applied_on date not null,
        offered_annual_ctc numeric(14,2),
        offered_joining_date date,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        candidate_id uniqueidentifier not null,
        created_by_user_id uniqueidentifier,
        hired_employee_id uniqueidentifier,
        id uniqueidentifier not null,
        job_opening_id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        offer_status nvarchar(24) not null check ((offer_status in ('NotExtended','Extended','Accepted','Declined'))),
        stage nvarchar(24) not null check ((stage in ('Applied','Screening','Interview','Offer','Hired','Rejected','Withdrawn'))),
        rejection_reason nvarchar(500),
        primary key (id)
    );

create table application_stage_changes (
        changed_at_utc datetimeoffset(7) not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        changed_by_user_id uniqueidentifier,
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        job_application_id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        from_stage nvarchar(24) check ((from_stage in ('Applied','Screening','Interview','Offer','Hired','Rejected','Withdrawn'))),
        to_stage nvarchar(24) not null check ((to_stage in ('Applied','Screening','Interview','Offer','Hired','Rejected','Withdrawn'))),
        notes nvarchar(500),
        primary key (id)
    );

create table interviews (
        duration_minutes int not null,
        rating int,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        scheduled_at_utc datetimeoffset(7) not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        interviewer_employee_id uniqueidentifier not null,
        job_application_id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        mode nvarchar(24) not null check ((mode in ('InPerson','Video','Phone'))),
        result nvarchar(24) not null check ((result in ('Pending','Passed','Failed','NoShow'))),
        round_name nvarchar(120) not null,
        location nvarchar(500),
        feedback nvarchar(4000),
        primary key (id)
    );

create table review_cycles (
        manager_review_due date not null,
        period_end date not null,
        period_start date not null,
        rating_scale_max int not null,
        self_review_due date not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        status nvarchar(24) not null check ((status in ('Draft','Active','Closed'))),
        name nvarchar(150) not null,
        primary key (id)
    );

create table goals (
        progress_percent int not null,
        target_date date,
        weight_percent int not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        employee_id uniqueidentifier not null,
        id uniqueidentifier not null,
        review_cycle_id uniqueidentifier,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        status nvarchar(24) not null check ((status in ('NotStarted','InProgress','Completed','Cancelled'))),
        title nvarchar(200) not null,
        description nvarchar(2000),
        primary key (id)
    );

create table performance_reviews (
        manager_rating int,
        self_rating int,
        created_at_utc datetimeoffset(7) not null,
        manager_submitted_at_utc datetimeoffset(7),
        row_version bigint not null,
        self_submitted_at_utc datetimeoffset(7),
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        employee_id uniqueidentifier not null,
        id uniqueidentifier not null,
        review_cycle_id uniqueidentifier not null,
        reviewer_employee_id uniqueidentifier,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        status nvarchar(24) not null check ((status in ('PendingSelf','PendingManager','Completed'))),
        manager_comments nvarchar(4000),
        self_comments nvarchar(4000),
        primary key (id)
    );

create table expense_categories (
        claim_limit numeric(12,2),
        is_active bit not null,
        requires_receipt bit not null,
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

create table expense_claims (
        currency_code nvarchar(3) not null,
        total_amount numeric(14,2) not null,
        created_at_utc datetimeoffset(7) not null,
        finance_decided_at_utc datetimeoffset(7),
        manager_decided_at_utc datetimeoffset(7),
        reimbursed_at_utc datetimeoffset(7),
        row_version bigint not null,
        submitted_at_utc datetimeoffset(7),
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        employee_id uniqueidentifier not null,
        finance_decided_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        manager_decided_by_user_id uniqueidentifier,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        status nvarchar(24) not null check ((status in ('Draft','Submitted','ManagerApproved','Approved','Rejected','Reimbursed','Cancelled'))),
        payment_reference nvarchar(120),
        title nvarchar(200) not null,
        decision_comments nvarchar(500),
        primary key (id)
    );

create table expense_items (
        amount numeric(12,2) not null,
        expense_date date not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        expense_category_id uniqueidentifier not null,
        expense_claim_id uniqueidentifier not null,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        receipt_content_type nvarchar(120),
        description nvarchar(500) not null,
        receipt_storage_key nvarchar(500),
        receipt_file_name nvarchar(255),
        primary key (id)
    );

create table asset_categories (
        is_active bit not null,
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

create table assets (
        purchase_cost numeric(14,2),
        purchase_date date,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        asset_category_id uniqueidentifier not null,
        branch_id uniqueidentifier,
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        asset_condition nvarchar(24) not null check ((asset_condition in ('New','Good','Fair','Damaged'))),
        status nvarchar(24) not null check ((status in ('Available','Assigned','UnderRepair','Retired','Lost'))),
        asset_tag nvarchar(64) not null,
        serial_number nvarchar(120),
        name nvarchar(150) not null,
        notes nvarchar(1000),
        primary key (id)
    );

create table asset_assignments (
        assigned_on date not null,
        expected_return_on date,
        returned_on date,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        asset_id uniqueidentifier not null,
        created_by_user_id uniqueidentifier,
        employee_id uniqueidentifier not null,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        condition_on_return nvarchar(24) check ((condition_on_return in ('New','Good','Fair','Damaged'))),
        notes nvarchar(500),
        primary key (id)
    );

create table training_courses (
        duration_hours numeric(6,2) not null,
        is_active bit not null,
        is_mandatory bit not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        code nvarchar(32) not null,
        category nvarchar(120),
        title nvarchar(200) not null,
        description nvarchar(4000),
        primary key (id)
    );

create table training_sessions (
        capacity int not null,
        created_at_utc datetimeoffset(7) not null,
        ends_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        starts_at_utc datetimeoffset(7) not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        training_course_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        delivery_mode nvarchar(24) not null check ((delivery_mode in ('Classroom','Virtual','SelfPaced'))),
        status nvarchar(24) not null check ((status in ('Scheduled','Completed','Cancelled'))),
        trainer nvarchar(200) not null,
        location nvarchar(500),
        primary key (id)
    );

create table training_enrollments (
        completed_on date,
        score numeric(5,2),
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        employee_id uniqueidentifier not null,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        training_session_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        status nvarchar(24) not null check ((status in ('Enrolled','Attended','Completed','NoShow','Cancelled'))),
        feedback nvarchar(2000),
        primary key (id)
    );

create table helpdesk_categories (
        is_active bit not null,
        sla_hours int not null,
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

create table helpdesk_tickets (
        created_at_utc datetimeoffset(7) not null,
        due_at_utc datetimeoffset(7) not null,
        resolved_at_utc datetimeoffset(7),
        row_version bigint not null,
        ticket_number bigint not null,
        updated_at_utc datetimeoffset(7),
        assignee_user_id uniqueidentifier,
        created_by_user_id uniqueidentifier,
        helpdesk_category_id uniqueidentifier not null,
        id uniqueidentifier not null,
        requester_employee_id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        priority nvarchar(24) not null check ((priority in ('Low','Medium','High','Urgent'))),
        status nvarchar(24) not null check ((status in ('Open','InProgress','WaitingOnEmployee','Resolved','Closed'))),
        subject nvarchar(200) not null,
        description nvarchar(4000) not null,
        primary key (id)
    );

create table helpdesk_comments (
        is_internal bit not null,
        created_at_utc datetimeoffset(7) not null,
        posted_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        author_user_id uniqueidentifier,
        created_by_user_id uniqueidentifier,
        helpdesk_ticket_id uniqueidentifier not null,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        body nvarchar(4000) not null,
        primary key (id)
    );

create table headcount_plans (
        budget_amount numeric(16,2),
        plan_year int not null,
        planned_headcount int not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        branch_id uniqueidentifier,
        created_by_user_id uniqueidentifier,
        department_id uniqueidentifier not null,
        designation_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        notes nvarchar(1000),
        primary key (id)
    );

create table knowledge_articles (
        is_published bit not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        category nvarchar(120),
        title nvarchar(200) not null,
        content nvarchar(max) not null,
        primary key (id)
    );

create table assistant_exchanges (
        asked_at_utc datetimeoffset(7) not null,
        created_at_utc datetimeoffset(7) not null,
        row_version bigint not null,
        updated_at_utc datetimeoffset(7),
        created_by_user_id uniqueidentifier,
        id uniqueidentifier not null,
        tenant_id uniqueidentifier not null,
        updated_by_user_id uniqueidentifier,
        user_id uniqueidentifier not null,
        mode nvarchar(24) not null check ((mode in ('Generative','KnowledgeSearch'))),
        source_article_ids nvarchar(2000),
        answer nvarchar(max) not null,
        question nvarchar(max) not null,
        primary key (id)
    );

-- Indexes and candidate keys
create index ix_application_stage_changes 
       on application_stage_changes (tenant_id, job_application_id, changed_at_utc);
create index ix_asset_assignments_asset 
       on asset_assignments (tenant_id, asset_id, assigned_on);
create index ix_asset_assignments_employee 
       on asset_assignments (tenant_id, employee_id, returned_on);
alter table asset_categories 
       add constraint ux_asset_categories_code unique (tenant_id, code);
create index ix_assets_status 
       on assets (tenant_id, status);
alter table assets 
       add constraint ux_assets_tag unique (tenant_id, asset_tag);
create index ix_assistant_exchanges_user 
       on assistant_exchanges (tenant_id, user_id, asked_at_utc);
create index ix_candidates_name 
       on candidates (tenant_id, full_name);
alter table candidates 
       add constraint ux_candidates_email unique (tenant_id, email);
create index ix_employee_salary_employee 
       on employee_salary_details (tenant_id, employee_id, effective_from);
alter table employee_salary_details 
       add constraint ux_employee_salary_effective unique (tenant_id, employee_id, effective_from);
alter table expense_categories 
       add constraint ux_expense_categories_code unique (tenant_id, code);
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
alter table helpdesk_categories 
       add constraint ux_helpdesk_categories_code unique (tenant_id, code);
create index ix_helpdesk_comments_ticket 
       on helpdesk_comments (tenant_id, helpdesk_ticket_id, posted_at_utc);
create index ix_helpdesk_tickets_requester 
       on helpdesk_tickets (tenant_id, requester_employee_id);
create index ix_helpdesk_tickets_status 
       on helpdesk_tickets (tenant_id, status, due_at_utc);
alter table helpdesk_tickets 
       add constraint ux_helpdesk_tickets_number unique (tenant_id, ticket_number);
create index ix_interviews_application 
       on interviews (tenant_id, job_application_id);
create index ix_interviews_interviewer 
       on interviews (tenant_id, interviewer_employee_id, scheduled_at_utc);
create index ix_job_applications_opening_stage 
       on job_applications (tenant_id, job_opening_id, stage);
alter table job_applications 
       add constraint ux_job_applications_candidate unique (tenant_id, job_opening_id, candidate_id);
create index ix_job_openings_status 
       on job_openings (tenant_id, status);
alter table job_openings 
       add constraint ux_job_openings_code unique (tenant_id, code);
create index ix_knowledge_articles_published 
       on knowledge_articles (tenant_id, is_published);
alter table payroll_runs 
       add constraint ux_payroll_runs_period unique (tenant_id, payroll_year, payroll_month);
alter table payroll_settings 
       add constraint ux_payroll_settings_tenant unique (tenant_id);
create index ix_payslip_lines_payslip 
       on payslip_lines (tenant_id, payslip_id, sort_order);
create index ix_payslips_employee 
       on payslips (tenant_id, employee_id);
alter table payslips 
       add constraint ux_payslip_run_employee unique (tenant_id, payroll_run_id, employee_id);
create index ix_performance_reviews_reviewer 
       on performance_reviews (tenant_id, reviewer_employee_id, status);
alter table performance_reviews 
       add constraint ux_performance_reviews_cycle_employee unique (tenant_id, review_cycle_id, employee_id);
create index ix_review_cycles_period 
       on review_cycles (tenant_id, period_start);
create index ix_salary_components_structure 
       on salary_components (tenant_id, salary_structure_id, sort_order);
alter table salary_components 
       add constraint ux_salary_components_code unique (tenant_id, salary_structure_id, code);
alter table salary_structures 
       add constraint ux_salary_structures_code unique (tenant_id, code);
alter table training_courses 
       add constraint ux_training_courses_code unique (tenant_id, code);
create index ix_training_enrollments_employee 
       on training_enrollments (tenant_id, employee_id);
alter table training_enrollments 
       add constraint ux_training_enrollments_session_employee unique (tenant_id, training_session_id, employee_id);
create index ix_training_sessions_start 
       on training_sessions (tenant_id, starts_at_utc);

-- Development simulator provider removed: keep any old rows but disable them.
update biometric_api_configurations set provider_type = 'GenericRest', is_enabled = false where provider_type = 'Simulator';
declare @drop_provider_type nvarchar(max) = (
    select N'alter table biometric_api_configurations drop constraint ' + quotename(cc.name)
    from sys.check_constraints cc
    join sys.columns c on c.object_id = cc.parent_object_id and c.column_id = cc.parent_column_id
    where cc.parent_object_id = object_id(N'biometric_api_configurations') and c.name = N'provider_type')
if @drop_provider_type is not null exec sp_executesql @drop_provider_type;
alter table biometric_api_configurations add constraint ck_biometric_api_configurations_provider_type check (provider_type in ('GenericRest','WebhookPush'));
declare @drop_event_type nvarchar(max) = (
    select N'alter table notification_settings drop constraint ' + quotename(cc.name)
    from sys.check_constraints cc
    join sys.columns c on c.object_id = cc.parent_object_id and c.column_id = cc.parent_column_id
    where cc.parent_object_id = object_id(N'notification_settings') and c.name = N'event_type')
if @drop_event_type is not null exec sp_executesql @drop_event_type;
alter table notification_settings add constraint ck_notification_settings_event_type check (event_type in ('LeaveSubmitted','LeaveApproved','LeaveRejected','LeaveCancelled','RegularizationSubmitted','RegularizationReviewed','MissingPunch','LateArrivalLimitExceeded','Announcement','HrUpdate','BiometricSyncFailed','PayslipPublished','ExpenseSubmitted','ExpenseDecided','InterviewScheduled','ApplicationStageChanged','ReviewCycleLaunched','ReviewSubmitted','GoalAssigned','TrainingEnrollmentChanged','AssetAssigned','HelpdeskTicketUpdated'));

-- 'payroll.preview' became 'payroll.read'; renaming keeps every role grant.
update permissions set code = 'payroll.read', description = 'View payroll runs, payslips and payroll exports of all employees' where code = 'payroll.preview';
