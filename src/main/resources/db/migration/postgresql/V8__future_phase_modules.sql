-- V8: Future-phase modules (payroll processing, recruitment, performance and goals, expenses, assets,
-- training, helpdesk, workforce planning, HR assistant), removal of the development-only biometric
-- simulator provider, the leave approval trail notification events and the payroll permission rename.
-- The five reserved payroll tables from V1 never had a write path; they are recreated with the full model.
do $$
begin
    if exists (select 1 from salary_structures) or exists (select 1 from salary_components) or exists (select 1 from employee_salary_details) or exists (select 1 from payroll_runs) or exists (select 1 from payslips) then
        raise exception 'V8 recreates the reserved payroll tables, but they contain rows. Migrate them manually first.';
    end if;
end $$;
drop table if exists payslips, payroll_runs, employee_salary_details, salary_components, salary_structures cascade;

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
        component_type varchar(24) not null check ((component_type in ('Earning','Deduction'))),
        base_component_code varchar(32),
        calculation varchar(32) not null check ((calculation in ('Fixed','PercentOfCtc','PercentOfComponent','Remainder'))),
        code varchar(32) not null,
        name varchar(120) not null,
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
        status varchar(24) not null check ((status in ('Draft','Calculated','Approved','Disbursed'))),
        payment_reference varchar(120),
        notes varchar(500),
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
        component_type varchar(24) not null check ((component_type in ('Earning','Deduction'))),
        component_code varchar(32) not null,
        component_name varchar(120) not null,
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
        pay_day_basis varchar(24) not null check ((pay_day_basis in ('CalendarDays','FixedDays'))),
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
        employment_type varchar(24) not null check ((employment_type in ('FullTime','PartTime','Contract','Intern'))),
        status varchar(24) not null check ((status in ('Draft','Open','OnHold','Closed','Filled'))),
        code varchar(32) not null,
        title varchar(150) not null,
        description varchar(4000),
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
        source varchar(24) not null check ((source in ('Referral','JobPortal','CareersSite','Agency','Campus','Other'))),
        phone varchar(32),
        resume_content_type varchar(120),
        current_company varchar(150),
        email varchar(200) not null,
        full_name varchar(200) not null,
        resume_storage_key varchar(500),
        notes varchar(2000),
        resume_file_name varchar(255),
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
        offer_status varchar(24) not null check ((offer_status in ('NotExtended','Extended','Accepted','Declined'))),
        stage varchar(24) not null check ((stage in ('Applied','Screening','Interview','Offer','Hired','Rejected','Withdrawn'))),
        rejection_reason varchar(500),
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
        from_stage varchar(24) check ((from_stage in ('Applied','Screening','Interview','Offer','Hired','Rejected','Withdrawn'))),
        to_stage varchar(24) not null check ((to_stage in ('Applied','Screening','Interview','Offer','Hired','Rejected','Withdrawn'))),
        notes varchar(500),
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
        mode varchar(24) not null check ((mode in ('InPerson','Video','Phone'))),
        result varchar(24) not null check ((result in ('Pending','Passed','Failed','NoShow'))),
        round_name varchar(120) not null,
        location varchar(500),
        feedback varchar(4000),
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
        status varchar(24) not null check ((status in ('Draft','Active','Closed'))),
        name varchar(150) not null,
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
        status varchar(24) not null check ((status in ('NotStarted','InProgress','Completed','Cancelled'))),
        title varchar(200) not null,
        description varchar(2000),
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
        status varchar(24) not null check ((status in ('PendingSelf','PendingManager','Completed'))),
        manager_comments varchar(4000),
        self_comments varchar(4000),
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
        status varchar(24) not null check ((status in ('Draft','Submitted','ManagerApproved','Approved','Rejected','Reimbursed','Cancelled'))),
        payment_reference varchar(120),
        title varchar(200) not null,
        decision_comments varchar(500),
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
        asset_condition varchar(24) not null check ((asset_condition in ('New','Good','Fair','Damaged'))),
        status varchar(24) not null check ((status in ('Available','Assigned','UnderRepair','Retired','Lost'))),
        asset_tag varchar(64) not null,
        serial_number varchar(120),
        name varchar(150) not null,
        notes varchar(1000),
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
        condition_on_return varchar(24) check ((condition_on_return in ('New','Good','Fair','Damaged'))),
        notes varchar(500),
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
        delivery_mode varchar(24) not null check ((delivery_mode in ('Classroom','Virtual','SelfPaced'))),
        status varchar(24) not null check ((status in ('Scheduled','Completed','Cancelled'))),
        trainer varchar(200) not null,
        location varchar(500),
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
        status varchar(24) not null check ((status in ('Enrolled','Attended','Completed','NoShow','Cancelled'))),
        feedback varchar(2000),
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
        priority varchar(24) not null check ((priority in ('Low','Medium','High','Urgent'))),
        status varchar(24) not null check ((status in ('Open','InProgress','WaitingOnEmployee','Resolved','Closed'))),
        subject varchar(200) not null,
        description varchar(4000) not null,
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
        mode varchar(24) not null check ((mode in ('Generative','KnowledgeSearch'))),
        source_article_ids varchar(2000),
        answer varchar(8000) not null,
        question varchar(8000) not null,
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

-- Relational integrity (same conventions as V5)
alter table salary_structures
    add constraint fk_salary_structures_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table salary_structures
    add constraint fk_salary_structures_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table salary_structures
    add constraint fk_salary_structures_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table salary_components
    add constraint fk_salary_components_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table salary_components
    add constraint fk_salary_components_salary_structure_id
    foreign key (salary_structure_id) references salary_structures (id)
    on delete restrict deferrable initially deferred;
alter table salary_components
    add constraint fk_salary_components_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table salary_components
    add constraint fk_salary_components_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table employee_salary_details
    add constraint fk_employee_salary_details_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table employee_salary_details
    add constraint fk_employee_salary_details_employee_id
    foreign key (employee_id) references employees (id)
    on delete restrict deferrable initially deferred;
alter table employee_salary_details
    add constraint fk_employee_salary_details_salary_structure_id
    foreign key (salary_structure_id) references salary_structures (id)
    on delete restrict deferrable initially deferred;
alter table employee_salary_details
    add constraint fk_employee_salary_details_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table employee_salary_details
    add constraint fk_employee_salary_details_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table payroll_runs
    add constraint fk_payroll_runs_approved_by_user_id
    foreign key (approved_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table payroll_runs
    add constraint fk_payroll_runs_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table payroll_runs
    add constraint fk_payroll_runs_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table payroll_runs
    add constraint fk_payroll_runs_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table payslips
    add constraint fk_payslips_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table payslips
    add constraint fk_payslips_employee_id
    foreign key (employee_id) references employees (id)
    on delete restrict deferrable initially deferred;
alter table payslips
    add constraint fk_payslips_payroll_run_id
    foreign key (payroll_run_id) references payroll_runs (id)
    on delete cascade deferrable initially deferred;
alter table payslips
    add constraint fk_payslips_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table payslips
    add constraint fk_payslips_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table payslip_lines
    add constraint fk_payslip_lines_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table payslip_lines
    add constraint fk_payslip_lines_payslip_id
    foreign key (payslip_id) references payslips (id)
    on delete cascade deferrable initially deferred;
alter table payslip_lines
    add constraint fk_payslip_lines_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table payslip_lines
    add constraint fk_payslip_lines_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table payroll_settings
    add constraint fk_payroll_settings_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table payroll_settings
    add constraint fk_payroll_settings_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table payroll_settings
    add constraint fk_payroll_settings_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table job_openings
    add constraint fk_job_openings_branch_id
    foreign key (branch_id) references branches (id)
    on delete restrict deferrable initially deferred;
alter table job_openings
    add constraint fk_job_openings_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table job_openings
    add constraint fk_job_openings_department_id
    foreign key (department_id) references departments (id)
    on delete restrict deferrable initially deferred;
alter table job_openings
    add constraint fk_job_openings_designation_id
    foreign key (designation_id) references designations (id)
    on delete restrict deferrable initially deferred;
alter table job_openings
    add constraint fk_job_openings_hiring_manager_employee_id
    foreign key (hiring_manager_employee_id) references employees (id)
    on delete set null deferrable initially deferred;
alter table job_openings
    add constraint fk_job_openings_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table job_openings
    add constraint fk_job_openings_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table candidates
    add constraint fk_candidates_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table candidates
    add constraint fk_candidates_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table candidates
    add constraint fk_candidates_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table job_applications
    add constraint fk_job_applications_candidate_id
    foreign key (candidate_id) references candidates (id)
    on delete restrict deferrable initially deferred;
alter table job_applications
    add constraint fk_job_applications_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table job_applications
    add constraint fk_job_applications_hired_employee_id
    foreign key (hired_employee_id) references employees (id)
    on delete set null deferrable initially deferred;
alter table job_applications
    add constraint fk_job_applications_job_opening_id
    foreign key (job_opening_id) references job_openings (id)
    on delete restrict deferrable initially deferred;
alter table job_applications
    add constraint fk_job_applications_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table job_applications
    add constraint fk_job_applications_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table application_stage_changes
    add constraint fk_application_stage_changes_changed_by_user_id
    foreign key (changed_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table application_stage_changes
    add constraint fk_application_stage_changes_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table application_stage_changes
    add constraint fk_application_stage_changes_job_application_id
    foreign key (job_application_id) references job_applications (id)
    on delete cascade deferrable initially deferred;
alter table application_stage_changes
    add constraint fk_application_stage_changes_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table application_stage_changes
    add constraint fk_application_stage_changes_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table interviews
    add constraint fk_interviews_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table interviews
    add constraint fk_interviews_interviewer_employee_id
    foreign key (interviewer_employee_id) references employees (id)
    on delete restrict deferrable initially deferred;
alter table interviews
    add constraint fk_interviews_job_application_id
    foreign key (job_application_id) references job_applications (id)
    on delete cascade deferrable initially deferred;
alter table interviews
    add constraint fk_interviews_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table interviews
    add constraint fk_interviews_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table review_cycles
    add constraint fk_review_cycles_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table review_cycles
    add constraint fk_review_cycles_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table review_cycles
    add constraint fk_review_cycles_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table goals
    add constraint fk_goals_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table goals
    add constraint fk_goals_employee_id
    foreign key (employee_id) references employees (id)
    on delete restrict deferrable initially deferred;
alter table goals
    add constraint fk_goals_review_cycle_id
    foreign key (review_cycle_id) references review_cycles (id)
    on delete restrict deferrable initially deferred;
alter table goals
    add constraint fk_goals_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table goals
    add constraint fk_goals_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table performance_reviews
    add constraint fk_performance_reviews_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table performance_reviews
    add constraint fk_performance_reviews_employee_id
    foreign key (employee_id) references employees (id)
    on delete restrict deferrable initially deferred;
alter table performance_reviews
    add constraint fk_performance_reviews_review_cycle_id
    foreign key (review_cycle_id) references review_cycles (id)
    on delete restrict deferrable initially deferred;
alter table performance_reviews
    add constraint fk_performance_reviews_reviewer_employee_id
    foreign key (reviewer_employee_id) references employees (id)
    on delete set null deferrable initially deferred;
alter table performance_reviews
    add constraint fk_performance_reviews_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table performance_reviews
    add constraint fk_performance_reviews_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table expense_categories
    add constraint fk_expense_categories_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table expense_categories
    add constraint fk_expense_categories_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table expense_categories
    add constraint fk_expense_categories_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table expense_claims
    add constraint fk_expense_claims_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table expense_claims
    add constraint fk_expense_claims_employee_id
    foreign key (employee_id) references employees (id)
    on delete restrict deferrable initially deferred;
alter table expense_claims
    add constraint fk_expense_claims_finance_decided_by_user_id
    foreign key (finance_decided_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table expense_claims
    add constraint fk_expense_claims_manager_decided_by_user_id
    foreign key (manager_decided_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table expense_claims
    add constraint fk_expense_claims_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table expense_claims
    add constraint fk_expense_claims_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table expense_items
    add constraint fk_expense_items_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table expense_items
    add constraint fk_expense_items_expense_category_id
    foreign key (expense_category_id) references expense_categories (id)
    on delete restrict deferrable initially deferred;
alter table expense_items
    add constraint fk_expense_items_expense_claim_id
    foreign key (expense_claim_id) references expense_claims (id)
    on delete cascade deferrable initially deferred;
alter table expense_items
    add constraint fk_expense_items_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table expense_items
    add constraint fk_expense_items_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table asset_categories
    add constraint fk_asset_categories_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table asset_categories
    add constraint fk_asset_categories_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table asset_categories
    add constraint fk_asset_categories_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table assets
    add constraint fk_assets_asset_category_id
    foreign key (asset_category_id) references asset_categories (id)
    on delete restrict deferrable initially deferred;
alter table assets
    add constraint fk_assets_branch_id
    foreign key (branch_id) references branches (id)
    on delete restrict deferrable initially deferred;
alter table assets
    add constraint fk_assets_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table assets
    add constraint fk_assets_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table assets
    add constraint fk_assets_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table asset_assignments
    add constraint fk_asset_assignments_asset_id
    foreign key (asset_id) references assets (id)
    on delete restrict deferrable initially deferred;
alter table asset_assignments
    add constraint fk_asset_assignments_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table asset_assignments
    add constraint fk_asset_assignments_employee_id
    foreign key (employee_id) references employees (id)
    on delete restrict deferrable initially deferred;
alter table asset_assignments
    add constraint fk_asset_assignments_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table asset_assignments
    add constraint fk_asset_assignments_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table training_courses
    add constraint fk_training_courses_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table training_courses
    add constraint fk_training_courses_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table training_courses
    add constraint fk_training_courses_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table training_sessions
    add constraint fk_training_sessions_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table training_sessions
    add constraint fk_training_sessions_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table training_sessions
    add constraint fk_training_sessions_training_course_id
    foreign key (training_course_id) references training_courses (id)
    on delete restrict deferrable initially deferred;
alter table training_sessions
    add constraint fk_training_sessions_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table training_enrollments
    add constraint fk_training_enrollments_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table training_enrollments
    add constraint fk_training_enrollments_employee_id
    foreign key (employee_id) references employees (id)
    on delete restrict deferrable initially deferred;
alter table training_enrollments
    add constraint fk_training_enrollments_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table training_enrollments
    add constraint fk_training_enrollments_training_session_id
    foreign key (training_session_id) references training_sessions (id)
    on delete cascade deferrable initially deferred;
alter table training_enrollments
    add constraint fk_training_enrollments_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table helpdesk_categories
    add constraint fk_helpdesk_categories_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table helpdesk_categories
    add constraint fk_helpdesk_categories_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table helpdesk_categories
    add constraint fk_helpdesk_categories_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table helpdesk_tickets
    add constraint fk_helpdesk_tickets_assignee_user_id
    foreign key (assignee_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table helpdesk_tickets
    add constraint fk_helpdesk_tickets_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table helpdesk_tickets
    add constraint fk_helpdesk_tickets_helpdesk_category_id
    foreign key (helpdesk_category_id) references helpdesk_categories (id)
    on delete restrict deferrable initially deferred;
alter table helpdesk_tickets
    add constraint fk_helpdesk_tickets_requester_employee_id
    foreign key (requester_employee_id) references employees (id)
    on delete restrict deferrable initially deferred;
alter table helpdesk_tickets
    add constraint fk_helpdesk_tickets_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table helpdesk_tickets
    add constraint fk_helpdesk_tickets_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table helpdesk_comments
    add constraint fk_helpdesk_comments_author_user_id
    foreign key (author_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table helpdesk_comments
    add constraint fk_helpdesk_comments_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table helpdesk_comments
    add constraint fk_helpdesk_comments_helpdesk_ticket_id
    foreign key (helpdesk_ticket_id) references helpdesk_tickets (id)
    on delete cascade deferrable initially deferred;
alter table helpdesk_comments
    add constraint fk_helpdesk_comments_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table helpdesk_comments
    add constraint fk_helpdesk_comments_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table headcount_plans
    add constraint fk_headcount_plans_branch_id
    foreign key (branch_id) references branches (id)
    on delete restrict deferrable initially deferred;
alter table headcount_plans
    add constraint fk_headcount_plans_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table headcount_plans
    add constraint fk_headcount_plans_department_id
    foreign key (department_id) references departments (id)
    on delete restrict deferrable initially deferred;
alter table headcount_plans
    add constraint fk_headcount_plans_designation_id
    foreign key (designation_id) references designations (id)
    on delete restrict deferrable initially deferred;
alter table headcount_plans
    add constraint fk_headcount_plans_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table headcount_plans
    add constraint fk_headcount_plans_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table knowledge_articles
    add constraint fk_knowledge_articles_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table knowledge_articles
    add constraint fk_knowledge_articles_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table knowledge_articles
    add constraint fk_knowledge_articles_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table assistant_exchanges
    add constraint fk_assistant_exchanges_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table assistant_exchanges
    add constraint fk_assistant_exchanges_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;
alter table assistant_exchanges
    add constraint fk_assistant_exchanges_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;
alter table assistant_exchanges
    add constraint fk_assistant_exchanges_user_id
    foreign key (user_id) references users (id)
    on delete cascade deferrable initially deferred;

-- Join indexes for foreign keys
create index ix_employee_salary_details_salary_structure_id on employee_salary_details (tenant_id, salary_structure_id);
create index ix_payroll_runs_approved_by_user_id on payroll_runs (tenant_id, approved_by_user_id);
create index ix_payslips_payroll_run_id on payslips (tenant_id, payroll_run_id);
create index ix_job_openings_branch_id on job_openings (tenant_id, branch_id);
create index ix_job_openings_department_id on job_openings (tenant_id, department_id);
create index ix_job_openings_designation_id on job_openings (tenant_id, designation_id);
create index ix_job_openings_hiring_manager_employee_id on job_openings (tenant_id, hiring_manager_employee_id);
create index ix_job_applications_candidate_id on job_applications (tenant_id, candidate_id);
create index ix_job_applications_hired_employee_id on job_applications (tenant_id, hired_employee_id);
create index ix_application_stage_changes_changed_by_user_id on application_stage_changes (tenant_id, changed_by_user_id);
create index ix_goals_review_cycle_id on goals (tenant_id, review_cycle_id);
create index ix_performance_reviews_employee_id on performance_reviews (tenant_id, employee_id);
create index ix_performance_reviews_review_cycle_id on performance_reviews (tenant_id, review_cycle_id);
create index ix_expense_claims_finance_decided_by_user_id on expense_claims (tenant_id, finance_decided_by_user_id);
create index ix_expense_claims_manager_decided_by_user_id on expense_claims (tenant_id, manager_decided_by_user_id);
create index ix_expense_items_expense_category_id on expense_items (tenant_id, expense_category_id);
create index ix_assets_asset_category_id on assets (tenant_id, asset_category_id);
create index ix_assets_branch_id on assets (tenant_id, branch_id);
create index ix_training_sessions_training_course_id on training_sessions (tenant_id, training_course_id);
create index ix_training_enrollments_training_session_id on training_enrollments (tenant_id, training_session_id);
create index ix_helpdesk_tickets_assignee_user_id on helpdesk_tickets (tenant_id, assignee_user_id);
create index ix_helpdesk_tickets_helpdesk_category_id on helpdesk_tickets (tenant_id, helpdesk_category_id);
create index ix_helpdesk_comments_author_user_id on helpdesk_comments (tenant_id, author_user_id);
create index ix_headcount_plans_branch_id on headcount_plans (tenant_id, branch_id);
create index ix_headcount_plans_department_id on headcount_plans (tenant_id, department_id);
create index ix_headcount_plans_designation_id on headcount_plans (tenant_id, designation_id);

-- Development simulator provider removed: keep any old rows but disable them.
update biometric_api_configurations set provider_type = 'GenericRest', is_enabled = false where provider_type = 'Simulator';
alter table biometric_api_configurations drop constraint if exists biometric_api_configurations_provider_type_check;
alter table biometric_api_configurations add constraint biometric_api_configurations_provider_type_check check (provider_type in ('GenericRest','WebhookPush'));
alter table notification_settings drop constraint if exists notification_settings_event_type_check;
alter table notification_settings add constraint notification_settings_event_type_check check (event_type in ('LeaveSubmitted','LeaveApproved','LeaveRejected','LeaveCancelled','RegularizationSubmitted','RegularizationReviewed','MissingPunch','LateArrivalLimitExceeded','Announcement','HrUpdate','BiometricSyncFailed','PayslipPublished','ExpenseSubmitted','ExpenseDecided','InterviewScheduled','ApplicationStageChanged','ReviewCycleLaunched','ReviewSubmitted','GoalAssigned','TrainingEnrollmentChanged','AssetAssigned','HelpdeskTicketUpdated'));

-- 'payroll.preview' became 'payroll.read'; renaming keeps every role grant.
update permissions set code = 'payroll.read', description = 'View payroll runs, payslips and payroll exports of all employees' where code = 'payroll.preview';

-- New tables stay private to the backend role (see V6).
revoke all on all tables in schema hrm from public;
do $$
declare role_name text;
begin
    foreach role_name in array array['anon', 'authenticated'] loop
        if exists (select 1 from pg_roles where rolname = role_name) then
            execute format('revoke all on all tables in schema hrm from %I', role_name);
        end if;
    end loop;
end $$;
