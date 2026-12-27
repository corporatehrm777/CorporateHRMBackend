-- Relational integrity and query indexes for PostgreSQL/Supabase.
-- All constraints are deferrable so multi-entity application transactions can insert in dependency order.

alter table announcement_targets
    add constraint fk_announcement_targets_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table announcement_targets
    add constraint fk_announcement_targets_announcement_id
    foreign key (announcement_id) references announcements (id)
    on delete cascade deferrable initially deferred;

alter table announcement_targets
    add constraint fk_announcement_targets_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table announcement_targets
    add constraint fk_announcement_targets_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table announcements
    add constraint fk_announcements_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table announcements
    add constraint fk_announcements_published_by_user_id
    foreign key (published_by_user_id) references users (id)
    on delete restrict deferrable initially deferred;

alter table announcements
    add constraint fk_announcements_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table announcements
    add constraint fk_announcements_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table attendance_adjustments
    add constraint fk_attendance_adjustments_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table attendance_adjustments
    add constraint fk_attendance_adjustments_attendance_record_id
    foreign key (attendance_record_id) references attendance_records (id)
    on delete cascade deferrable initially deferred;

alter table attendance_adjustments
    add constraint fk_attendance_adjustments_regularization_request_id
    foreign key (regularization_request_id) references attendance_regularization_requests (id)
    on delete set null deferrable initially deferred;

alter table attendance_adjustments
    add constraint fk_attendance_adjustments_adjusted_by_user_id
    foreign key (adjusted_by_user_id) references users (id)
    on delete restrict deferrable initially deferred;

alter table attendance_adjustments
    add constraint fk_attendance_adjustments_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table attendance_adjustments
    add constraint fk_attendance_adjustments_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table attendance_details
    add constraint fk_attendance_details_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table attendance_details
    add constraint fk_attendance_details_attendance_record_id
    foreign key (attendance_record_id) references attendance_records (id)
    on delete cascade deferrable initially deferred;

alter table attendance_details
    add constraint fk_attendance_details_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table attendance_details
    add constraint fk_attendance_details_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table attendance_records
    add constraint fk_attendance_records_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table attendance_records
    add constraint fk_attendance_records_employee_id
    foreign key (employee_id) references employees (id)
    on delete restrict deferrable initially deferred;

alter table attendance_records
    add constraint fk_attendance_records_shift_id
    foreign key (shift_id) references shifts (id)
    on delete set null deferrable initially deferred;

alter table attendance_records
    add constraint fk_attendance_records_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table attendance_records
    add constraint fk_attendance_records_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table attendance_regularization_requests
    add constraint fk_attendance_regularization_requests_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table attendance_regularization_requests
    add constraint fk_attendance_regularization_requests_attendance_record_id
    foreign key (attendance_record_id) references attendance_records (id)
    on delete set null deferrable initially deferred;

alter table attendance_regularization_requests
    add constraint fk_attendance_regularization_requests_employee_id
    foreign key (employee_id) references employees (id)
    on delete restrict deferrable initially deferred;

alter table attendance_regularization_requests
    add constraint fk_attendance_regularization_requests_manager_reviewer_id
    foreign key (manager_reviewer_id) references users (id)
    on delete set null deferrable initially deferred;

alter table attendance_regularization_requests
    add constraint fk_attendance_regularization_requests_hr_reviewer_id
    foreign key (hr_reviewer_id) references users (id)
    on delete set null deferrable initially deferred;

alter table attendance_regularization_requests
    add constraint fk_attendance_regularization_requests_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table attendance_regularization_requests
    add constraint fk_attendance_regularization_requests_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table audit_logs
    add constraint fk_audit_logs_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table audit_logs
    add constraint fk_audit_logs_actor_user_id
    foreign key (actor_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table biometric_api_configurations
    add constraint fk_biometric_api_configurations_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table biometric_api_configurations
    add constraint fk_biometric_api_configurations_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table biometric_api_configurations
    add constraint fk_biometric_api_configurations_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table biometric_machines
    add constraint fk_biometric_machines_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table biometric_machines
    add constraint fk_biometric_machines_branch_id
    foreign key (branch_id) references branches (id)
    on delete restrict deferrable initially deferred;

alter table biometric_machines
    add constraint fk_biometric_machines_api_configuration_id
    foreign key (api_configuration_id) references biometric_api_configurations (id)
    on delete restrict deferrable initially deferred;

alter table biometric_machines
    add constraint fk_biometric_machines_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table biometric_machines
    add constraint fk_biometric_machines_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table biometric_sync_logs
    add constraint fk_biometric_sync_logs_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table biometric_sync_logs
    add constraint fk_biometric_sync_logs_api_configuration_id
    foreign key (api_configuration_id) references biometric_api_configurations (id)
    on delete restrict deferrable initially deferred;

alter table biometric_sync_logs
    add constraint fk_biometric_sync_logs_biometric_machine_id
    foreign key (biometric_machine_id) references biometric_machines (id)
    on delete set null deferrable initially deferred;

alter table biometric_sync_logs
    add constraint fk_biometric_sync_logs_parent_sync_log_id
    foreign key (parent_sync_log_id) references biometric_sync_logs (id)
    on delete set null deferrable initially deferred;

alter table biometric_sync_logs
    add constraint fk_biometric_sync_logs_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table biometric_sync_logs
    add constraint fk_biometric_sync_logs_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table branch_holiday_mappings
    add constraint fk_branch_holiday_mappings_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table branch_holiday_mappings
    add constraint fk_branch_holiday_mappings_branch_id
    foreign key (branch_id) references branches (id)
    on delete cascade deferrable initially deferred;

alter table branch_holiday_mappings
    add constraint fk_branch_holiday_mappings_holiday_calendar_id
    foreign key (holiday_calendar_id) references holiday_calendars (id)
    on delete cascade deferrable initially deferred;

alter table branch_holiday_mappings
    add constraint fk_branch_holiday_mappings_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table branch_holiday_mappings
    add constraint fk_branch_holiday_mappings_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table branch_shift_assignments
    add constraint fk_branch_shift_assignments_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table branch_shift_assignments
    add constraint fk_branch_shift_assignments_branch_id
    foreign key (branch_id) references branches (id)
    on delete restrict deferrable initially deferred;

alter table branch_shift_assignments
    add constraint fk_branch_shift_assignments_shift_id
    foreign key (shift_id) references shifts (id)
    on delete restrict deferrable initially deferred;

alter table branch_shift_assignments
    add constraint fk_branch_shift_assignments_rotation_id
    foreign key (rotation_id) references shift_rotations (id)
    on delete restrict deferrable initially deferred;

alter table branch_shift_assignments
    add constraint fk_branch_shift_assignments_shift_policy_id
    foreign key (shift_policy_id) references shift_policies (id)
    on delete restrict deferrable initially deferred;

alter table branch_shift_assignments
    add constraint fk_branch_shift_assignments_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table branch_shift_assignments
    add constraint fk_branch_shift_assignments_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table branches
    add constraint fk_branches_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table branches
    add constraint fk_branches_state_id
    foreign key (state_id) references states (id)
    on delete restrict deferrable initially deferred;

alter table branches
    add constraint fk_branches_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table branches
    add constraint fk_branches_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table company_default_shift
    add constraint fk_company_default_shift_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table company_default_shift
    add constraint fk_company_default_shift_shift_id
    foreign key (shift_id) references shifts (id)
    on delete restrict deferrable initially deferred;

alter table company_default_shift
    add constraint fk_company_default_shift_rotation_id
    foreign key (rotation_id) references shift_rotations (id)
    on delete restrict deferrable initially deferred;

alter table company_default_shift
    add constraint fk_company_default_shift_shift_policy_id
    foreign key (shift_policy_id) references shift_policies (id)
    on delete restrict deferrable initially deferred;

alter table company_default_shift
    add constraint fk_company_default_shift_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table company_default_shift
    add constraint fk_company_default_shift_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table company_events
    add constraint fk_company_events_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table company_events
    add constraint fk_company_events_branch_id
    foreign key (branch_id) references branches (id)
    on delete set null deferrable initially deferred;

alter table company_events
    add constraint fk_company_events_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table company_events
    add constraint fk_company_events_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table company_settings
    add constraint fk_company_settings_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table company_settings
    add constraint fk_company_settings_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table company_settings
    add constraint fk_company_settings_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table department_shift_assignments
    add constraint fk_department_shift_assignments_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table department_shift_assignments
    add constraint fk_department_shift_assignments_department_id
    foreign key (department_id) references departments (id)
    on delete restrict deferrable initially deferred;

alter table department_shift_assignments
    add constraint fk_department_shift_assignments_shift_id
    foreign key (shift_id) references shifts (id)
    on delete restrict deferrable initially deferred;

alter table department_shift_assignments
    add constraint fk_department_shift_assignments_rotation_id
    foreign key (rotation_id) references shift_rotations (id)
    on delete restrict deferrable initially deferred;

alter table department_shift_assignments
    add constraint fk_department_shift_assignments_shift_policy_id
    foreign key (shift_policy_id) references shift_policies (id)
    on delete restrict deferrable initially deferred;

alter table department_shift_assignments
    add constraint fk_department_shift_assignments_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table department_shift_assignments
    add constraint fk_department_shift_assignments_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table departments
    add constraint fk_departments_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table departments
    add constraint fk_departments_parent_department_id
    foreign key (parent_department_id) references departments (id)
    on delete set null deferrable initially deferred;

alter table departments
    add constraint fk_departments_head_employee_id
    foreign key (head_employee_id) references employees (id)
    on delete set null deferrable initially deferred;

alter table departments
    add constraint fk_departments_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table departments
    add constraint fk_departments_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table designations
    add constraint fk_designations_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table designations
    add constraint fk_designations_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table designations
    add constraint fk_designations_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table employee_documents
    add constraint fk_employee_documents_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table employee_documents
    add constraint fk_employee_documents_employee_id
    foreign key (employee_id) references employees (id)
    on delete restrict deferrable initially deferred;

alter table employee_documents
    add constraint fk_employee_documents_uploaded_by_user_id
    foreign key (uploaded_by_user_id) references users (id)
    on delete restrict deferrable initially deferred;

alter table employee_documents
    add constraint fk_employee_documents_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table employee_documents
    add constraint fk_employee_documents_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table employee_employment_details
    add constraint fk_employee_employment_details_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table employee_employment_details
    add constraint fk_employee_employment_details_employee_id
    foreign key (employee_id) references employees (id)
    on delete cascade deferrable initially deferred;

alter table employee_employment_details
    add constraint fk_employee_employment_details_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table employee_employment_details
    add constraint fk_employee_employment_details_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table employee_holiday_assignments
    add constraint fk_employee_holiday_assignments_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table employee_holiday_assignments
    add constraint fk_employee_holiday_assignments_employee_id
    foreign key (employee_id) references employees (id)
    on delete cascade deferrable initially deferred;

alter table employee_holiday_assignments
    add constraint fk_employee_holiday_assignments_holiday_id
    foreign key (holiday_id) references holidays (id)
    on delete cascade deferrable initially deferred;

alter table employee_holiday_assignments
    add constraint fk_employee_holiday_assignments_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table employee_holiday_assignments
    add constraint fk_employee_holiday_assignments_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table employee_leave_balances
    add constraint fk_employee_leave_balances_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table employee_leave_balances
    add constraint fk_employee_leave_balances_employee_id
    foreign key (employee_id) references employees (id)
    on delete restrict deferrable initially deferred;

alter table employee_leave_balances
    add constraint fk_employee_leave_balances_leave_type_id
    foreign key (leave_type_id) references leave_types (id)
    on delete restrict deferrable initially deferred;

alter table employee_leave_balances
    add constraint fk_employee_leave_balances_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table employee_leave_balances
    add constraint fk_employee_leave_balances_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table employee_personal_details
    add constraint fk_employee_personal_details_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table employee_personal_details
    add constraint fk_employee_personal_details_employee_id
    foreign key (employee_id) references employees (id)
    on delete cascade deferrable initially deferred;

alter table employee_personal_details
    add constraint fk_employee_personal_details_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table employee_personal_details
    add constraint fk_employee_personal_details_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table employee_reporting_history
    add constraint fk_employee_reporting_history_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table employee_reporting_history
    add constraint fk_employee_reporting_history_employee_id
    foreign key (employee_id) references employees (id)
    on delete restrict deferrable initially deferred;

alter table employee_reporting_history
    add constraint fk_employee_reporting_history_previous_manager_id
    foreign key (previous_manager_id) references employees (id)
    on delete set null deferrable initially deferred;

alter table employee_reporting_history
    add constraint fk_employee_reporting_history_new_manager_id
    foreign key (new_manager_id) references employees (id)
    on delete set null deferrable initially deferred;

alter table employee_reporting_history
    add constraint fk_employee_reporting_history_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table employee_reporting_history
    add constraint fk_employee_reporting_history_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table employee_salary_details
    add constraint fk_employee_salary_details_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table employee_salary_details
    add constraint fk_employee_salary_details_employee_id
    foreign key (employee_id) references employees (id)
    on delete restrict deferrable initially deferred;

alter table employee_salary_details
    add constraint fk_employee_salary_details_salary_structure_id
    foreign key (salary_structure_id) references salary_structures (id)
    on delete restrict deferrable initially deferred;

alter table employee_salary_details
    add constraint fk_employee_salary_details_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table employee_salary_details
    add constraint fk_employee_salary_details_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table employee_shift_assignments
    add constraint fk_employee_shift_assignments_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table employee_shift_assignments
    add constraint fk_employee_shift_assignments_employee_id
    foreign key (employee_id) references employees (id)
    on delete restrict deferrable initially deferred;

alter table employee_shift_assignments
    add constraint fk_employee_shift_assignments_shift_id
    foreign key (shift_id) references shifts (id)
    on delete restrict deferrable initially deferred;

alter table employee_shift_assignments
    add constraint fk_employee_shift_assignments_rotation_id
    foreign key (rotation_id) references shift_rotations (id)
    on delete restrict deferrable initially deferred;

alter table employee_shift_assignments
    add constraint fk_employee_shift_assignments_shift_policy_id
    foreign key (shift_policy_id) references shift_policies (id)
    on delete restrict deferrable initially deferred;

alter table employee_shift_assignments
    add constraint fk_employee_shift_assignments_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table employee_shift_assignments
    add constraint fk_employee_shift_assignments_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table employee_status_history
    add constraint fk_employee_status_history_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table employee_status_history
    add constraint fk_employee_status_history_employee_id
    foreign key (employee_id) references employees (id)
    on delete restrict deferrable initially deferred;

alter table employee_status_history
    add constraint fk_employee_status_history_previous_branch_id
    foreign key (previous_branch_id) references branches (id)
    on delete set null deferrable initially deferred;

alter table employee_status_history
    add constraint fk_employee_status_history_new_branch_id
    foreign key (new_branch_id) references branches (id)
    on delete set null deferrable initially deferred;

alter table employee_status_history
    add constraint fk_employee_status_history_previous_department_id
    foreign key (previous_department_id) references departments (id)
    on delete set null deferrable initially deferred;

alter table employee_status_history
    add constraint fk_employee_status_history_new_department_id
    foreign key (new_department_id) references departments (id)
    on delete set null deferrable initially deferred;

alter table employee_status_history
    add constraint fk_employee_status_history_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table employee_status_history
    add constraint fk_employee_status_history_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table employees
    add constraint fk_employees_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table employees
    add constraint fk_employees_branch_id
    foreign key (branch_id) references branches (id)
    on delete restrict deferrable initially deferred;

alter table employees
    add constraint fk_employees_department_id
    foreign key (department_id) references departments (id)
    on delete restrict deferrable initially deferred;

alter table employees
    add constraint fk_employees_designation_id
    foreign key (designation_id) references designations (id)
    on delete restrict deferrable initially deferred;

alter table employees
    add constraint fk_employees_reporting_manager_id
    foreign key (reporting_manager_id) references employees (id)
    on delete set null deferrable initially deferred;

alter table employees
    add constraint fk_employees_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table employees
    add constraint fk_employees_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table holiday_calendars
    add constraint fk_holiday_calendars_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table holiday_calendars
    add constraint fk_holiday_calendars_state_id
    foreign key (state_id) references states (id)
    on delete set null deferrable initially deferred;

alter table holiday_calendars
    add constraint fk_holiday_calendars_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table holiday_calendars
    add constraint fk_holiday_calendars_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table holidays
    add constraint fk_holidays_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table holidays
    add constraint fk_holidays_holiday_calendar_id
    foreign key (holiday_calendar_id) references holiday_calendars (id)
    on delete cascade deferrable initially deferred;

alter table holidays
    add constraint fk_holidays_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table holidays
    add constraint fk_holidays_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table late_arrival_escalations
    add constraint fk_late_arrival_escalations_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table late_arrival_escalations
    add constraint fk_late_arrival_escalations_employee_id
    foreign key (employee_id) references employees (id)
    on delete cascade deferrable initially deferred;

alter table late_arrival_escalations
    add constraint fk_late_arrival_escalations_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table late_arrival_escalations
    add constraint fk_late_arrival_escalations_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table leave_applications
    add constraint fk_leave_applications_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table leave_applications
    add constraint fk_leave_applications_employee_id
    foreign key (employee_id) references employees (id)
    on delete restrict deferrable initially deferred;

alter table leave_applications
    add constraint fk_leave_applications_leave_type_id
    foreign key (leave_type_id) references leave_types (id)
    on delete restrict deferrable initially deferred;

alter table leave_applications
    add constraint fk_leave_applications_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table leave_applications
    add constraint fk_leave_applications_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table leave_approvals
    add constraint fk_leave_approvals_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table leave_approvals
    add constraint fk_leave_approvals_leave_application_id
    foreign key (leave_application_id) references leave_applications (id)
    on delete cascade deferrable initially deferred;

alter table leave_approvals
    add constraint fk_leave_approvals_approver_user_id
    foreign key (approver_user_id) references users (id)
    on delete restrict deferrable initially deferred;

alter table leave_approvals
    add constraint fk_leave_approvals_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table leave_approvals
    add constraint fk_leave_approvals_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table leave_policies
    add constraint fk_leave_policies_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table leave_policies
    add constraint fk_leave_policies_leave_type_id
    foreign key (leave_type_id) references leave_types (id)
    on delete cascade deferrable initially deferred;

alter table leave_policies
    add constraint fk_leave_policies_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table leave_policies
    add constraint fk_leave_policies_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table leave_transactions
    add constraint fk_leave_transactions_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table leave_transactions
    add constraint fk_leave_transactions_employee_id
    foreign key (employee_id) references employees (id)
    on delete restrict deferrable initially deferred;

alter table leave_transactions
    add constraint fk_leave_transactions_leave_type_id
    foreign key (leave_type_id) references leave_types (id)
    on delete restrict deferrable initially deferred;

alter table leave_transactions
    add constraint fk_leave_transactions_leave_application_id
    foreign key (leave_application_id) references leave_applications (id)
    on delete set null deferrable initially deferred;

alter table leave_transactions
    add constraint fk_leave_transactions_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table leave_transactions
    add constraint fk_leave_transactions_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table leave_types
    add constraint fk_leave_types_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table leave_types
    add constraint fk_leave_types_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table leave_types
    add constraint fk_leave_types_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table notification_recipients
    add constraint fk_notification_recipients_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table notification_recipients
    add constraint fk_notification_recipients_notification_id
    foreign key (notification_id) references notifications (id)
    on delete cascade deferrable initially deferred;

alter table notification_recipients
    add constraint fk_notification_recipients_user_id
    foreign key (user_id) references users (id)
    on delete cascade deferrable initially deferred;

alter table notification_recipients
    add constraint fk_notification_recipients_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table notification_recipients
    add constraint fk_notification_recipients_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table notification_settings
    add constraint fk_notification_settings_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table notification_settings
    add constraint fk_notification_settings_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table notification_settings
    add constraint fk_notification_settings_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table notifications
    add constraint fk_notifications_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table notifications
    add constraint fk_notifications_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table notifications
    add constraint fk_notifications_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table organization_hierarchy
    add constraint fk_organization_hierarchy_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table organization_hierarchy
    add constraint fk_organization_hierarchy_branch_id
    foreign key (branch_id) references branches (id)
    on delete restrict deferrable initially deferred;

alter table organization_hierarchy
    add constraint fk_organization_hierarchy_department_id
    foreign key (department_id) references departments (id)
    on delete restrict deferrable initially deferred;

alter table organization_hierarchy
    add constraint fk_organization_hierarchy_manager_employee_id
    foreign key (manager_employee_id) references employees (id)
    on delete set null deferrable initially deferred;

alter table organization_hierarchy
    add constraint fk_organization_hierarchy_parent_node_id
    foreign key (parent_node_id) references organization_hierarchy (id)
    on delete set null deferrable initially deferred;

alter table organization_hierarchy
    add constraint fk_organization_hierarchy_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table organization_hierarchy
    add constraint fk_organization_hierarchy_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table payroll_runs
    add constraint fk_payroll_runs_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table payroll_runs
    add constraint fk_payroll_runs_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table payroll_runs
    add constraint fk_payroll_runs_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table payslips
    add constraint fk_payslips_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table payslips
    add constraint fk_payslips_payroll_run_id
    foreign key (payroll_run_id) references payroll_runs (id)
    on delete cascade deferrable initially deferred;

alter table payslips
    add constraint fk_payslips_employee_id
    foreign key (employee_id) references employees (id)
    on delete restrict deferrable initially deferred;

alter table payslips
    add constraint fk_payslips_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table payslips
    add constraint fk_payslips_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table platform_settings
    add constraint fk_platform_settings_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table platform_settings
    add constraint fk_platform_settings_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table raw_punch_logs
    add constraint fk_raw_punch_logs_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table raw_punch_logs
    add constraint fk_raw_punch_logs_batch_sync_log_id
    foreign key (batch_sync_log_id) references biometric_sync_logs (id)
    on delete set null deferrable initially deferred;

alter table raw_punch_logs
    add constraint fk_raw_punch_logs_biometric_machine_id
    foreign key (biometric_machine_id) references biometric_machines (id)
    on delete set null deferrable initially deferred;

alter table raw_punch_logs
    add constraint fk_raw_punch_logs_employee_id
    foreign key (employee_id) references employees (id)
    on delete set null deferrable initially deferred;

alter table raw_punch_logs
    add constraint fk_raw_punch_logs_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table raw_punch_logs
    add constraint fk_raw_punch_logs_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table refresh_tokens
    add constraint fk_refresh_tokens_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table refresh_tokens
    add constraint fk_refresh_tokens_user_id
    foreign key (user_id) references users (id)
    on delete cascade deferrable initially deferred;

alter table role_permissions
    add constraint fk_role_permissions_role_id
    foreign key (role_id) references roles (id)
    on delete cascade deferrable initially deferred;

alter table role_permissions
    add constraint fk_role_permissions_permission_id
    foreign key (permission_id) references permissions (id)
    on delete cascade deferrable initially deferred;

alter table roles
    add constraint fk_roles_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table roles
    add constraint fk_roles_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table roles
    add constraint fk_roles_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table salary_components
    add constraint fk_salary_components_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table salary_components
    add constraint fk_salary_components_salary_structure_id
    foreign key (salary_structure_id) references salary_structures (id)
    on delete cascade deferrable initially deferred;

alter table salary_components
    add constraint fk_salary_components_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table salary_components
    add constraint fk_salary_components_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table salary_structures
    add constraint fk_salary_structures_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table salary_structures
    add constraint fk_salary_structures_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table salary_structures
    add constraint fk_salary_structures_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table shift_assignment_history
    add constraint fk_shift_assignment_history_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table shift_assignment_history
    add constraint fk_shift_assignment_history_employee_id
    foreign key (employee_id) references employees (id)
    on delete set null deferrable initially deferred;

alter table shift_assignment_history
    add constraint fk_shift_assignment_history_shift_id
    foreign key (shift_id) references shifts (id)
    on delete set null deferrable initially deferred;

alter table shift_assignment_history
    add constraint fk_shift_assignment_history_rotation_id
    foreign key (rotation_id) references shift_rotations (id)
    on delete set null deferrable initially deferred;

alter table shift_assignment_history
    add constraint fk_shift_assignment_history_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table shift_assignment_history
    add constraint fk_shift_assignment_history_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table shift_policies
    add constraint fk_shift_policies_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table shift_policies
    add constraint fk_shift_policies_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table shift_policies
    add constraint fk_shift_policies_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table shift_rotation_slots
    add constraint fk_shift_rotation_slots_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table shift_rotation_slots
    add constraint fk_shift_rotation_slots_rotation_id
    foreign key (rotation_id) references shift_rotations (id)
    on delete cascade deferrable initially deferred;

alter table shift_rotation_slots
    add constraint fk_shift_rotation_slots_shift_id
    foreign key (shift_id) references shifts (id)
    on delete set null deferrable initially deferred;

alter table shift_rotation_slots
    add constraint fk_shift_rotation_slots_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table shift_rotation_slots
    add constraint fk_shift_rotation_slots_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table shift_rotations
    add constraint fk_shift_rotations_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table shift_rotations
    add constraint fk_shift_rotations_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table shift_rotations
    add constraint fk_shift_rotations_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table shifts
    add constraint fk_shifts_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table shifts
    add constraint fk_shifts_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table shifts
    add constraint fk_shifts_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table states
    add constraint fk_states_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table states
    add constraint fk_states_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table states
    add constraint fk_states_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table tenant_configuration_history
    add constraint fk_tenant_configuration_history_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table tenant_configuration_history
    add constraint fk_tenant_configuration_history_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table tenant_configuration_history
    add constraint fk_tenant_configuration_history_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table tenants
    add constraint fk_tenants_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table tenants
    add constraint fk_tenants_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table user_roles
    add constraint fk_user_roles_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table user_roles
    add constraint fk_user_roles_user_id
    foreign key (user_id) references users (id)
    on delete cascade deferrable initially deferred;

alter table user_roles
    add constraint fk_user_roles_role_id
    foreign key (role_id) references roles (id)
    on delete cascade deferrable initially deferred;

alter table users
    add constraint fk_users_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table users
    add constraint fk_users_employee_id
    foreign key (employee_id) references employees (id)
    on delete set null deferrable initially deferred;

alter table users
    add constraint fk_users_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table users
    add constraint fk_users_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table weekly_off_configurations
    add constraint fk_weekly_off_configurations_tenant_id
    foreign key (tenant_id) references tenants (id)
    on delete cascade deferrable initially deferred;

alter table weekly_off_configurations
    add constraint fk_weekly_off_configurations_created_by_user_id
    foreign key (created_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table weekly_off_configurations
    add constraint fk_weekly_off_configurations_updated_by_user_id
    foreign key (updated_by_user_id) references users (id)
    on delete set null deferrable initially deferred;

alter table announcement_targets add constraint ck_announcement_target_entity check ((target_type = 'Company' and target_entity_id is null) or (target_type <> 'Company' and target_entity_id is not null));
alter table branch_shift_assignments add constraint ck_branch_assignment_schedule check ((shift_id is null) <> (rotation_id is null));
alter table company_default_shift add constraint ck_company_assignment_schedule check ((shift_id is null) <> (rotation_id is null));
alter table department_shift_assignments add constraint ck_department_assignment_schedule check ((shift_id is null) <> (rotation_id is null));
alter table employee_shift_assignments add constraint ck_employee_assignment_schedule check ((shift_id is null) <> (rotation_id is null));
alter table weekly_off_configurations add constraint ck_weekly_off_scope_target check ((scope_level = 'Company' and scope_entity_id is null) or (scope_level <> 'Company' and scope_entity_id is not null));
alter table holiday_calendars add constraint ck_holiday_calendar_state_scope check ((scope_type = 'StateWise' and state_id is not null) or (scope_type <> 'StateWise' and state_id is null));
alter table payroll_runs add constraint ck_payroll_month check (payroll_month between 1 and 12);
alter table platform_settings add constraint ck_password_length_order check (password_min_length <= password_max_length);

create index ix_announcements_published_by_user_id on announcements (tenant_id, published_by_user_id);
create index ix_attendance_adjustments_adjusted_by_user_id on attendance_adjustments (tenant_id, adjusted_by_user_id);
create index ix_attendance_adjustments_regularization_request_id on attendance_adjustments (tenant_id, regularization_request_id);
create index ix_attendance_details_attendance_record_id on attendance_details (tenant_id, attendance_record_id);
create index ix_attendance_records_shift_id on attendance_records (tenant_id, shift_id);
create index ix_attendance_regularization_requests_attendance_record_id on attendance_regularization_requests (tenant_id, attendance_record_id);
create index ix_attendance_regularization_requests_hr_reviewer_id on attendance_regularization_requests (tenant_id, hr_reviewer_id);
create index ix_attendance_regularization_requests_manager_reviewer_id on attendance_regularization_requests (tenant_id, manager_reviewer_id);
create index ix_biometric_machines_api_configuration_id on biometric_machines (tenant_id, api_configuration_id);
create index ix_biometric_machines_branch_id on biometric_machines (tenant_id, branch_id);
create index ix_biometric_sync_logs_api_configuration_id on biometric_sync_logs (tenant_id, api_configuration_id);
create index ix_biometric_sync_logs_biometric_machine_id on biometric_sync_logs (tenant_id, biometric_machine_id);
create index ix_biometric_sync_logs_parent_sync_log_id on biometric_sync_logs (tenant_id, parent_sync_log_id);
create index ix_branch_holiday_mappings_holiday_calendar_id on branch_holiday_mappings (tenant_id, holiday_calendar_id);
create index ix_branch_shift_assignments_rotation_id on branch_shift_assignments (tenant_id, rotation_id);
create index ix_branch_shift_assignments_shift_id on branch_shift_assignments (tenant_id, shift_id);
create index ix_branch_shift_assignments_shift_policy_id on branch_shift_assignments (tenant_id, shift_policy_id);
create index ix_branches_state_id on branches (tenant_id, state_id);
create index ix_company_default_shift_rotation_id on company_default_shift (tenant_id, rotation_id);
create index ix_company_default_shift_shift_id on company_default_shift (tenant_id, shift_id);
create index ix_company_default_shift_shift_policy_id on company_default_shift (tenant_id, shift_policy_id);
create index ix_company_events_branch_id on company_events (tenant_id, branch_id);
create index ix_department_shift_assignments_rotation_id on department_shift_assignments (tenant_id, rotation_id);
create index ix_department_shift_assignments_shift_id on department_shift_assignments (tenant_id, shift_id);
create index ix_department_shift_assignments_shift_policy_id on department_shift_assignments (tenant_id, shift_policy_id);
create index ix_departments_head_employee_id on departments (tenant_id, head_employee_id);
create index ix_departments_parent_department_id on departments (tenant_id, parent_department_id);
create index ix_employee_documents_uploaded_by_user_id on employee_documents (tenant_id, uploaded_by_user_id);
create index ix_employee_employment_details_employee_id on employee_employment_details (tenant_id, employee_id);
create index ix_employee_holiday_assignments_holiday_id on employee_holiday_assignments (tenant_id, holiday_id);
create index ix_employee_leave_balances_leave_type_id on employee_leave_balances (tenant_id, leave_type_id);
create index ix_employee_reporting_history_new_manager_id on employee_reporting_history (tenant_id, new_manager_id);
create index ix_employee_reporting_history_previous_manager_id on employee_reporting_history (tenant_id, previous_manager_id);
create index ix_employee_salary_details_employee_id on employee_salary_details (tenant_id, employee_id);
create index ix_employee_salary_details_salary_structure_id on employee_salary_details (tenant_id, salary_structure_id);
create index ix_employee_shift_assignments_rotation_id on employee_shift_assignments (tenant_id, rotation_id);
create index ix_employee_shift_assignments_shift_id on employee_shift_assignments (tenant_id, shift_id);
create index ix_employee_shift_assignments_shift_policy_id on employee_shift_assignments (tenant_id, shift_policy_id);
create index ix_employee_status_history_new_branch_id on employee_status_history (tenant_id, new_branch_id);
create index ix_employee_status_history_new_department_id on employee_status_history (tenant_id, new_department_id);
create index ix_employee_status_history_previous_branch_id on employee_status_history (tenant_id, previous_branch_id);
create index ix_employee_status_history_previous_department_id on employee_status_history (tenant_id, previous_department_id);
create index ix_holiday_calendars_state_id on holiday_calendars (tenant_id, state_id);
create index ix_leave_applications_leave_type_id on leave_applications (tenant_id, leave_type_id);
create index ix_leave_approvals_approver_user_id on leave_approvals (tenant_id, approver_user_id);
create index ix_leave_approvals_leave_application_id on leave_approvals (tenant_id, leave_application_id);
create index ix_leave_transactions_leave_application_id on leave_transactions (tenant_id, leave_application_id);
create index ix_leave_transactions_leave_type_id on leave_transactions (tenant_id, leave_type_id);
create index ix_notification_recipients_notification_id on notification_recipients (tenant_id, notification_id);
create index ix_organization_hierarchy_department_id on organization_hierarchy (tenant_id, department_id);
create index ix_organization_hierarchy_manager_employee_id on organization_hierarchy (tenant_id, manager_employee_id);
create index ix_organization_hierarchy_parent_node_id on organization_hierarchy (tenant_id, parent_node_id);
create index ix_payslips_employee_id on payslips (tenant_id, employee_id);
create index ix_payslips_payroll_run_id on payslips (tenant_id, payroll_run_id);
create index ix_raw_punch_logs_batch_sync_log_id on raw_punch_logs (tenant_id, batch_sync_log_id);
create index ix_raw_punch_logs_biometric_machine_id on raw_punch_logs (tenant_id, biometric_machine_id);
create index ix_refresh_tokens_user_id on refresh_tokens (tenant_id, user_id);
create index ix_role_permissions_permission_id on role_permissions (permission_id);
create index ix_salary_components_salary_structure_id on salary_components (tenant_id, salary_structure_id);
create index ix_shift_assignment_history_employee_id on shift_assignment_history (tenant_id, employee_id);
create index ix_shift_assignment_history_rotation_id on shift_assignment_history (tenant_id, rotation_id);
create index ix_shift_assignment_history_shift_id on shift_assignment_history (tenant_id, shift_id);
create index ix_shift_rotation_slots_shift_id on shift_rotation_slots (tenant_id, shift_id);
create index ix_user_roles_role_id on user_roles (tenant_id, role_id);
create index ix_user_roles_user_id on user_roles (tenant_id, user_id);

-- 267 foreign keys and 65 non-redundant join/tenant indexes.
