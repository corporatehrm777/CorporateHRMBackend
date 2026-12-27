-- Keep HRM private from Supabase PostgREST roles. The backend JDBC role remains the object owner.
revoke all on schema hrm from public;
revoke all on all tables in schema hrm from public;
revoke all on all sequences in schema hrm from public;
revoke all on all functions in schema hrm from public;
alter default privileges in schema hrm revoke all on tables from public;
alter default privileges in schema hrm revoke all on sequences from public;
alter default privileges in schema hrm revoke all on functions from public;

-- Supabase defines anon/authenticated roles; keep this migration usable on ordinary PostgreSQL too.
do $$
declare role_name text;
begin
    foreach role_name in array array['anon', 'authenticated'] loop
        if exists (select 1 from pg_roles where rolname = role_name) then
            execute format('revoke all on schema hrm from %I', role_name);
            execute format('revoke all on all tables in schema hrm from %I', role_name);
            execute format('revoke all on all sequences in schema hrm from %I', role_name);
            execute format('revoke all on all functions in schema hrm from %I', role_name);
            execute format('alter default privileges in schema hrm revoke all on tables from %I', role_name);
            execute format('alter default privileges in schema hrm revoke all on sequences from %I', role_name);
            execute format('alter default privileges in schema hrm revoke all on functions from %I', role_name);
        end if;
    end loop;
end $$;

-- PostgreSQL locale-aware btree indexes do not always support LIKE 'prefix%'; pattern_ops does.
create index ix_employees_tenant_name_pattern
    on employees (tenant_id, full_name varchar_pattern_ops);
create index ix_employees_tenant_code_pattern
    on employees (tenant_id, employee_code varchar_pattern_ops);
create index ix_employees_tenant_email_pattern
    on employees (tenant_id, work_email varchar_pattern_ops);

-- Candidate keys that are implicit in the domain model but not expressible portably in JPA.
create unique index ux_roles_global_name on roles (name) where tenant_id is null;
create unique index ux_platform_settings_singleton on platform_settings ((true));
create unique index ux_salary_components_structure_code
    on salary_components (tenant_id, salary_structure_id, code);
create unique index ux_employee_salary_effective
    on employee_salary_details (tenant_id, employee_id, effective_from);
create unique index ux_payslip_run_employee
    on payslips (tenant_id, payroll_run_id, employee_id);

-- JSON is stored as text for SQL Server portability; PostgreSQL still validates its shape at the boundary.
alter table biometric_api_configurations add constraint ck_biometric_mapping_json
    check (field_mapping_json is null or jsonb_typeof(field_mapping_json::jsonb) = 'object');
alter table audit_logs add constraint ck_audit_old_json
    check (old_values_json is null or jsonb_typeof(old_values_json::jsonb) is not null);
alter table audit_logs add constraint ck_audit_new_json
    check (new_values_json is null or jsonb_typeof(new_values_json::jsonb) is not null);
alter table tenant_configuration_history add constraint ck_tenant_history_previous_json
    check (previous_json is null or jsonb_typeof(previous_json::jsonb) is not null);
alter table tenant_configuration_history add constraint ck_tenant_history_new_json
    check (jsonb_typeof(new_json::jsonb) is not null);
