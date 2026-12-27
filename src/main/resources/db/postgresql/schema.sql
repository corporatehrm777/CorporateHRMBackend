-- HRMS PostgreSQL / Supabase fresh-install schema.
--
-- Run this entire file once in the Supabase SQL Editor. It is the consolidated final state after
-- Flyway V1 through V10, generated from the verified JPA/Flyway schema on PostgreSQL.
-- Migration fingerprint (SHA-256): 2aadb52a21d5849a0f0b79aba7a8ed78fc5e6054b2662d28ad4c6f91670ca426
-- This script is intentionally fail-closed: it refuses to run when the private `hrm` schema already
-- contains tables. Existing installations must continue to use Flyway migrations.
--
-- The application, not PostgREST, owns this schema. Do not add `hrm` to Supabase Exposed schemas.
-- Connect the backend as the installing database owner or explicitly grant a dedicated backend role.

BEGIN;

DO $fresh_install_guard$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM pg_catalog.pg_class c
        JOIN pg_catalog.pg_namespace n ON n.oid = c.relnamespace
        WHERE n.nspname = 'hrm' AND c.relkind IN ('r', 'p')
    ) THEN
        RAISE EXCEPTION 'The hrm schema already contains tables. Use Flyway migrations instead of the fresh-install schema.';
    END IF;
END
$fresh_install_guard$;

CREATE SCHEMA IF NOT EXISTS hrm;
CREATE SCHEMA IF NOT EXISTS extensions;
CREATE EXTENSION IF NOT EXISTS btree_gist WITH SCHEMA extensions;
--
-- PostgreSQL database dump
--


-- Dumped from database version 16.13 (Homebrew)
-- Dumped by pg_dump version 16.13 (Homebrew)

SET statement_timeout = 0;
SET lock_timeout = 0;
SET idle_in_transaction_session_timeout = 0;
SET client_encoding = 'UTF8';
SET standard_conforming_strings = on;
SELECT pg_catalog.set_config('search_path', '', false);
SET check_function_bodies = false;
SET xmloption = content;
SET client_min_messages = warning;
SET row_security = off;

--
-- Name: hrm; Type: SCHEMA; Schema: -; Owner: -
--



SET default_tablespace = '';

SET default_table_access_method = heap;

--
-- Name: announcement_targets; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.announcement_targets (
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    announcement_id uuid NOT NULL,
    created_by_user_id uuid,
    id uuid NOT NULL,
    target_entity_id uuid,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    target_type character varying(24) NOT NULL,
    CONSTRAINT announcement_targets_target_type_check CHECK (((target_type)::text = ANY ((ARRAY['Company'::character varying, 'Branch'::character varying, 'Department'::character varying, 'Designation'::character varying, 'Employee'::character varying])::text[]))),
    CONSTRAINT ck_announcement_target_entity CHECK (((((target_type)::text = 'Company'::text) AND (target_entity_id IS NULL)) OR (((target_type)::text <> 'Company'::text) AND (target_entity_id IS NOT NULL))))
);


--
-- Name: announcements; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.announcements (
    is_published boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    expires_at_utc timestamp(6) with time zone,
    published_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    published_by_user_id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    priority character varying(24) NOT NULL,
    title character varying(200) NOT NULL,
    body character varying(4000) NOT NULL,
    CONSTRAINT announcements_priority_check CHECK (((priority)::text = ANY ((ARRAY['Normal'::character varying, 'Important'::character varying, 'Urgent'::character varying])::text[])))
);


--
-- Name: application_stage_changes; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.application_stage_changes (
    changed_at_utc timestamp(6) with time zone NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    changed_by_user_id uuid,
    created_by_user_id uuid,
    id uuid NOT NULL,
    job_application_id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    from_stage character varying(24),
    to_stage character varying(24) NOT NULL,
    notes character varying(500),
    CONSTRAINT application_stage_changes_from_stage_check CHECK (((from_stage)::text = ANY ((ARRAY['Applied'::character varying, 'Screening'::character varying, 'Interview'::character varying, 'Offer'::character varying, 'Hired'::character varying, 'Rejected'::character varying, 'Withdrawn'::character varying])::text[]))),
    CONSTRAINT application_stage_changes_to_stage_check CHECK (((to_stage)::text = ANY ((ARRAY['Applied'::character varying, 'Screening'::character varying, 'Interview'::character varying, 'Offer'::character varying, 'Hired'::character varying, 'Rejected'::character varying, 'Withdrawn'::character varying])::text[])))
);


--
-- Name: asset_assignments; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.asset_assignments (
    assigned_on date NOT NULL,
    expected_return_on date,
    returned_on date,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    asset_id uuid NOT NULL,
    created_by_user_id uuid,
    employee_id uuid NOT NULL,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    condition_on_return character varying(24),
    notes character varying(500),
    CONSTRAINT asset_assignments_condition_on_return_check CHECK (((condition_on_return)::text = ANY ((ARRAY['New'::character varying, 'Good'::character varying, 'Fair'::character varying, 'Damaged'::character varying])::text[])))
);


--
-- Name: asset_categories; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.asset_categories (
    is_active boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    code character varying(32) NOT NULL,
    name character varying(120) NOT NULL
);


--
-- Name: assets; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.assets (
    purchase_cost numeric(14,2),
    purchase_date date,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    asset_category_id uuid NOT NULL,
    branch_id uuid,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    asset_condition character varying(24) NOT NULL,
    status character varying(24) NOT NULL,
    asset_tag character varying(64) NOT NULL,
    serial_number character varying(120),
    name character varying(150) NOT NULL,
    notes character varying(1000),
    CONSTRAINT assets_asset_condition_check CHECK (((asset_condition)::text = ANY ((ARRAY['New'::character varying, 'Good'::character varying, 'Fair'::character varying, 'Damaged'::character varying])::text[]))),
    CONSTRAINT assets_status_check CHECK (((status)::text = ANY ((ARRAY['Available'::character varying, 'Assigned'::character varying, 'UnderRepair'::character varying, 'Retired'::character varying, 'Lost'::character varying])::text[])))
);


--
-- Name: assistant_exchanges; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.assistant_exchanges (
    asked_at_utc timestamp(6) with time zone NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    user_id uuid NOT NULL,
    mode character varying(24) NOT NULL,
    source_article_ids character varying(2000),
    answer character varying(8000) NOT NULL,
    question character varying(8000) NOT NULL,
    CONSTRAINT assistant_exchanges_mode_check CHECK (((mode)::text = ANY ((ARRAY['Generative'::character varying, 'KnowledgeSearch'::character varying])::text[])))
);


--
-- Name: attendance_adjustments; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.attendance_adjustments (
    approved_at_utc timestamp(6) with time zone NOT NULL,
    corrected_first_in_utc timestamp(6) with time zone,
    corrected_last_out_utc timestamp(6) with time zone,
    created_at_utc timestamp(6) with time zone NOT NULL,
    original_first_in_utc timestamp(6) with time zone,
    original_last_out_utc timestamp(6) with time zone,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    adjusted_by_user_id uuid NOT NULL,
    attendance_record_id uuid NOT NULL,
    created_by_user_id uuid,
    id uuid NOT NULL,
    regularization_request_id uuid,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    corrected_status character varying(32) NOT NULL,
    original_status character varying(32) NOT NULL,
    adjustment_reason character varying(500) NOT NULL,
    CONSTRAINT attendance_adjustments_corrected_status_check CHECK (((corrected_status)::text = ANY ((ARRAY['Present'::character varying, 'Absent'::character varying, 'HalfDay'::character varying, 'WeeklyOff'::character varying, 'Holiday'::character varying, 'Leave'::character varying, 'WorkFromHome'::character varying, 'OnDuty'::character varying, 'MissingPunch'::character varying, 'AttendanceException'::character varying])::text[]))),
    CONSTRAINT attendance_adjustments_original_status_check CHECK (((original_status)::text = ANY ((ARRAY['Present'::character varying, 'Absent'::character varying, 'HalfDay'::character varying, 'WeeklyOff'::character varying, 'Holiday'::character varying, 'Leave'::character varying, 'WorkFromHome'::character varying, 'OnDuty'::character varying, 'MissingPunch'::character varying, 'AttendanceException'::character varying])::text[])))
);


--
-- Name: attendance_details; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.attendance_details (
    duration_minutes integer NOT NULL,
    sequence_order integer NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    end_utc timestamp(6) with time zone,
    row_version bigint NOT NULL,
    start_utc timestamp(6) with time zone NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    attendance_record_id uuid NOT NULL,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    interval_type character varying(24) NOT NULL,
    notes character varying(300),
    CONSTRAINT attendance_details_interval_type_check CHECK (((interval_type)::text = ANY ((ARRAY['Work'::character varying, 'Break'::character varying, 'Invalid'::character varying])::text[])))
);


--
-- Name: attendance_records; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.attendance_records (
    attendance_date date NOT NULL,
    break_minutes integer NOT NULL,
    early_departure_minutes integer NOT NULL,
    gross_minutes integer NOT NULL,
    has_configuration_exception boolean NOT NULL,
    has_invalid_sequence boolean NOT NULL,
    has_missing_punch boolean NOT NULL,
    is_early_departure boolean NOT NULL,
    is_finalized boolean NOT NULL,
    is_late_arrival boolean NOT NULL,
    late_minutes integer NOT NULL,
    net_working_minutes integer NOT NULL,
    overtime_minutes integer NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    finalized_at_utc timestamp(6) with time zone,
    first_punch_in_utc timestamp(6) with time zone,
    last_punch_out_utc timestamp(6) with time zone,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    employee_id uuid NOT NULL,
    id uuid NOT NULL,
    shift_id uuid,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    status character varying(32) NOT NULL,
    shift_name_snapshot character varying(150),
    exception_notes character varying(500),
    CONSTRAINT attendance_records_status_check CHECK (((status)::text = ANY ((ARRAY['Present'::character varying, 'Absent'::character varying, 'HalfDay'::character varying, 'WeeklyOff'::character varying, 'Holiday'::character varying, 'Leave'::character varying, 'WorkFromHome'::character varying, 'OnDuty'::character varying, 'MissingPunch'::character varying, 'AttendanceException'::character varying])::text[])))
);


--
-- Name: attendance_regularization_requests; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.attendance_regularization_requests (
    attendance_date date NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    existing_first_in_utc timestamp(6) with time zone,
    existing_last_out_utc timestamp(6) with time zone,
    hr_reviewed_at_utc timestamp(6) with time zone,
    manager_reviewed_at_utc timestamp(6) with time zone,
    requested_in_utc timestamp(6) with time zone NOT NULL,
    requested_out_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    attendance_record_id uuid,
    created_by_user_id uuid,
    employee_id uuid NOT NULL,
    hr_reviewer_id uuid,
    id uuid NOT NULL,
    manager_reviewer_id uuid,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    requested_status character varying(32) NOT NULL,
    status character varying(32) NOT NULL,
    supporting_document_content_type character varying(128),
    supporting_document_name character varying(260),
    supporting_document_storage_key character varying(400),
    reviewer_comment character varying(500),
    reason character varying(600) NOT NULL,
    CONSTRAINT attendance_regularization_requests_requested_status_check CHECK (((requested_status)::text = ANY ((ARRAY['Present'::character varying, 'Absent'::character varying, 'HalfDay'::character varying, 'WeeklyOff'::character varying, 'Holiday'::character varying, 'Leave'::character varying, 'WorkFromHome'::character varying, 'OnDuty'::character varying, 'MissingPunch'::character varying, 'AttendanceException'::character varying])::text[]))),
    CONSTRAINT attendance_regularization_requests_status_check CHECK (((status)::text = ANY ((ARRAY['Pending'::character varying, 'ManagerApproved'::character varying, 'Approved'::character varying, 'Rejected'::character varying, 'Cancelled'::character varying])::text[])))
);


--
-- Name: audit_logs; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.audit_logs (
    row_version bigint NOT NULL,
    timestamp_utc timestamp(6) with time zone NOT NULL,
    actor_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid,
    action character varying(50) NOT NULL,
    correlation_id character varying(100),
    entity_id character varying(100) NOT NULL,
    entity_name character varying(100) NOT NULL,
    actor_email character varying(200),
    new_values_json text,
    old_values_json text,
    CONSTRAINT ck_audit_new_json CHECK (((new_values_json IS NULL) OR (jsonb_typeof((new_values_json)::jsonb) IS NOT NULL))),
    CONSTRAINT ck_audit_old_json CHECK (((old_values_json IS NULL) OR (jsonb_typeof((old_values_json)::jsonb) IS NOT NULL)))
);


--
-- Name: biometric_api_configurations; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.biometric_api_configurations (
    is_enabled boolean NOT NULL,
    sync_interval_minutes integer,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    auth_type character varying(32) NOT NULL,
    provider_type character varying(32) NOT NULL,
    device_time_zone character varying(64),
    api_key_header_name character varying(100),
    name character varying(150) NOT NULL,
    base_url character varying(500),
    encrypted_credentials character varying(4000),
    field_mapping_json character varying(4000),
    CONSTRAINT biometric_api_configurations_auth_type_check CHECK (((auth_type)::text = ANY ((ARRAY['None'::character varying, 'ApiKeyHeader'::character varying, 'BearerToken'::character varying, 'Basic'::character varying])::text[]))),
    CONSTRAINT biometric_api_configurations_provider_type_check CHECK (((provider_type)::text = ANY ((ARRAY['GenericRest'::character varying, 'WebhookPush'::character varying])::text[]))),
    CONSTRAINT ck_biometric_mapping_json CHECK (((field_mapping_json IS NULL) OR (jsonb_typeof((field_mapping_json)::jsonb) = 'object'::text)))
);


--
-- Name: biometric_machines; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.biometric_machines (
    is_active boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    last_successful_sync_utc timestamp(6) with time zone,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    webhook_last_used_at_utc timestamp(6) with time zone,
    webhook_secret_created_at_utc timestamp(6) with time zone,
    api_configuration_id uuid NOT NULL,
    branch_id uuid NOT NULL,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    device_code character varying(64) NOT NULL,
    ip_address character varying(64),
    serial_number character varying(100),
    location_label character varying(150),
    machine_name character varying(150) NOT NULL,
    webhook_secret_encrypted character varying(500)
);


--
-- Name: biometric_sync_logs; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.biometric_sync_logs (
    duplicates_skipped integer NOT NULL,
    range_from_date date,
    range_to_date date,
    records_inserted integer NOT NULL,
    records_retrieved integer NOT NULL,
    rejected_count integer NOT NULL,
    retry_count integer NOT NULL,
    unmapped_count integer NOT NULL,
    completed_at_utc timestamp(6) with time zone,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    started_at_utc timestamp(6) with time zone NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    api_configuration_id uuid NOT NULL,
    biometric_machine_id uuid,
    created_by_user_id uuid,
    id uuid NOT NULL,
    parent_sync_log_id uuid,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    status character varying(24) NOT NULL,
    trigger_mode character varying(24) NOT NULL,
    error_message character varying(1000),
    CONSTRAINT biometric_sync_logs_status_check CHECK (((status)::text = ANY ((ARRAY['Success'::character varying, 'PartialFailure'::character varying, 'Failed'::character varying])::text[]))),
    CONSTRAINT biometric_sync_logs_trigger_mode_check CHECK (((trigger_mode)::text = ANY ((ARRAY['Scheduled'::character varying, 'Manual'::character varying, 'Webhook'::character varying, 'Retry'::character varying, 'Import'::character varying])::text[])))
);


--
-- Name: branch_holiday_mappings; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.branch_holiday_mappings (
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    branch_id uuid NOT NULL,
    created_by_user_id uuid,
    holiday_calendar_id uuid NOT NULL,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid
);


--
-- Name: branch_shift_assignments; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.branch_shift_assignments (
    effective_from date NOT NULL,
    effective_to date,
    is_active boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    branch_id uuid NOT NULL,
    created_by_user_id uuid,
    id uuid NOT NULL,
    rotation_id uuid,
    shift_id uuid,
    shift_policy_id uuid,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    CONSTRAINT ck_branch_assignment_schedule CHECK (((shift_id IS NULL) <> (rotation_id IS NULL)))
);


--
-- Name: branches; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.branches (
    is_active boolean NOT NULL,
    is_headquarters boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    state_id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    postal_code character varying(24),
    branch_code character varying(32) NOT NULL,
    phone character varying(32),
    city character varying(100) NOT NULL,
    name character varying(150) NOT NULL,
    address character varying(400)
);


--
-- Name: candidates; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.candidates (
    experience_years numeric(4,1),
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    source character varying(24) NOT NULL,
    phone character varying(32),
    resume_content_type character varying(120),
    current_company character varying(150),
    email character varying(200) NOT NULL,
    full_name character varying(200) NOT NULL,
    resume_storage_key character varying(500),
    notes character varying(2000),
    resume_file_name character varying(255),
    CONSTRAINT candidates_source_check CHECK (((source)::text = ANY ((ARRAY['Referral'::character varying, 'JobPortal'::character varying, 'CareersSite'::character varying, 'Agency'::character varying, 'Campus'::character varying, 'Other'::character varying])::text[])))
);


--
-- Name: company_default_shift; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.company_default_shift (
    effective_from date NOT NULL,
    effective_to date,
    is_active boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    rotation_id uuid,
    shift_id uuid,
    shift_policy_id uuid,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    CONSTRAINT ck_company_assignment_schedule CHECK (((shift_id IS NULL) <> (rotation_id IS NULL)))
);


--
-- Name: company_events; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.company_events (
    event_date date NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    branch_id uuid,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    category character varying(64),
    location character varying(200),
    title character varying(200) NOT NULL,
    description character varying(1500)
);


--
-- Name: company_settings; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.company_settings (
    attendance_auto_sync_interval_minutes integer NOT NULL,
    duplicate_punch_window_seconds integer NOT NULL,
    enable_birthday_visibility boolean NOT NULL,
    enable_email_notifications boolean NOT NULL,
    enable_work_anniversary_visibility boolean NOT NULL,
    max_optional_holidays_per_year integer NOT NULL,
    monthly_late_arrival_limit integer NOT NULL,
    require_hr_approval_for_leave boolean NOT NULL,
    require_hr_approval_for_regularization boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    late_escalation character varying(32) NOT NULL,
    default_time_zone_id character varying(64) NOT NULL,
    CONSTRAINT company_settings_late_escalation_check CHECK (((late_escalation)::text = ANY ((ARRAY['None'::character varying, 'NotifyManager'::character varying, 'NotifyManagerAndHr'::character varying])::text[])))
);


--
-- Name: department_shift_assignments; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.department_shift_assignments (
    effective_from date NOT NULL,
    effective_to date,
    is_active boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    department_id uuid NOT NULL,
    id uuid NOT NULL,
    rotation_id uuid,
    shift_id uuid,
    shift_policy_id uuid,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    CONSTRAINT ck_department_assignment_schedule CHECK (((shift_id IS NULL) <> (rotation_id IS NULL)))
);


--
-- Name: departments; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.departments (
    is_active boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    head_employee_id uuid,
    id uuid NOT NULL,
    parent_department_id uuid,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    code character varying(32) NOT NULL,
    name character varying(150) NOT NULL,
    description character varying(400)
);


--
-- Name: designations; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.designations (
    grade_level integer NOT NULL,
    is_active boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    code character varying(32) NOT NULL,
    title character varying(150) NOT NULL,
    description character varying(400)
);


--
-- Name: employee_documents; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.employee_documents (
    is_confidential boolean NOT NULL,
    is_current boolean NOT NULL,
    version integer NOT NULL,
    archived_at_utc timestamp(6) with time zone,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    size_bytes bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    uploaded_at_utc timestamp(6) with time zone NOT NULL,
    created_by_user_id uuid,
    document_group_id uuid NOT NULL,
    employee_id uuid NOT NULL,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    uploaded_by_user_id uuid NOT NULL,
    category character varying(40) NOT NULL,
    content_type character varying(120) NOT NULL,
    title character varying(200) NOT NULL,
    file_name character varying(260) NOT NULL,
    version_notes character varying(300),
    storage_key character varying(500) NOT NULL,
    CONSTRAINT employee_documents_category_check CHECK (((category)::text = ANY ((ARRAY['Identity'::character varying, 'Contract'::character varying, 'OfferLetter'::character varying, 'Tax'::character varying, 'Certification'::character varying, 'ExitClearance'::character varying, 'Other'::character varying])::text[])))
);


--
-- Name: employee_employment_details; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.employee_employment_details (
    exit_date date,
    is_exit_cleared boolean NOT NULL,
    joining_date date NOT NULL,
    last_working_day date,
    probation_end_date date,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    employee_id uuid NOT NULL,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    employment_status character varying(32) NOT NULL,
    employment_type character varying(32) NOT NULL,
    probation_status character varying(32) NOT NULL,
    resignation_reason character varying(500),
    exit_clearance_notes character varying(1000),
    CONSTRAINT employee_employment_details_employment_status_check CHECK (((employment_status)::text = ANY ((ARRAY['Active'::character varying, 'OnNotice'::character varying, 'Resigned'::character varying, 'Terminated'::character varying, 'Inactive'::character varying])::text[]))),
    CONSTRAINT employee_employment_details_employment_type_check CHECK (((employment_type)::text = ANY ((ARRAY['FullTime'::character varying, 'PartTime'::character varying, 'Contract'::character varying, 'Intern'::character varying])::text[]))),
    CONSTRAINT employee_employment_details_probation_status_check CHECK (((probation_status)::text = ANY ((ARRAY['OnProbation'::character varying, 'Confirmed'::character varying, 'Extended'::character varying])::text[])))
);


--
-- Name: employee_holiday_assignments; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.employee_holiday_assignments (
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    selected_at_utc timestamp(6) with time zone NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    employee_id uuid NOT NULL,
    holiday_id uuid NOT NULL,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid
);


--
-- Name: employee_leave_balances; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.employee_leave_balances (
    accrued numeric(6,2) NOT NULL,
    adjusted numeric(6,2) NOT NULL,
    leave_year integer NOT NULL,
    opening_balance numeric(6,2) NOT NULL,
    pending numeric(6,2) NOT NULL,
    used numeric(6,2) NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    employee_id uuid NOT NULL,
    id uuid NOT NULL,
    leave_type_id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid
);


--
-- Name: employee_personal_details; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.employee_personal_details (
    date_of_birth date,
    show_anniversary_to_peers boolean NOT NULL,
    show_birthday_to_peers boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    employee_id uuid NOT NULL,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    contact_number character varying(32),
    emergency_contact_phone character varying(32),
    emergency_contact_relation character varying(60),
    emergency_contact_name character varying(150),
    personal_email character varying(200),
    address character varying(500)
);


--
-- Name: employee_reporting_history; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.employee_reporting_history (
    effective_from date NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    employee_id uuid NOT NULL,
    id uuid NOT NULL,
    new_manager_id uuid,
    previous_manager_id uuid,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    reason character varying(400)
);


--
-- Name: employee_salary_details; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.employee_salary_details (
    annual_ctc numeric(14,2) NOT NULL,
    effective_from date NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    employee_id uuid NOT NULL,
    id uuid NOT NULL,
    salary_structure_id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    notes character varying(400)
);


--
-- Name: employee_shift_assignments; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.employee_shift_assignments (
    effective_from date NOT NULL,
    effective_to date,
    is_active boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    employee_id uuid NOT NULL,
    id uuid NOT NULL,
    rotation_id uuid,
    shift_id uuid,
    shift_policy_id uuid,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    CONSTRAINT ck_employee_assignment_schedule CHECK (((shift_id IS NULL) <> (rotation_id IS NULL)))
);


--
-- Name: employee_status_history; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.employee_status_history (
    effective_from date NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    employee_id uuid NOT NULL,
    id uuid NOT NULL,
    new_branch_id uuid,
    new_department_id uuid,
    previous_branch_id uuid,
    previous_department_id uuid,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    new_status character varying(32) NOT NULL,
    previous_status character varying(32) NOT NULL,
    reason character varying(400),
    CONSTRAINT employee_status_history_new_status_check CHECK (((new_status)::text = ANY ((ARRAY['Active'::character varying, 'OnNotice'::character varying, 'Resigned'::character varying, 'Terminated'::character varying, 'Inactive'::character varying])::text[]))),
    CONSTRAINT employee_status_history_previous_status_check CHECK (((previous_status)::text = ANY ((ARRAY['Active'::character varying, 'OnNotice'::character varying, 'Resigned'::character varying, 'Terminated'::character varying, 'Inactive'::character varying])::text[])))
);


--
-- Name: employees; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.employees (
    attendance_processing_enabled boolean NOT NULL,
    is_deleted boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    branch_id uuid NOT NULL,
    created_by_user_id uuid,
    department_id uuid NOT NULL,
    designation_id uuid NOT NULL,
    id uuid NOT NULL,
    reporting_manager_id uuid,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    employee_code character varying(32) NOT NULL,
    biometric_employee_code character varying(64),
    full_name character varying(200) NOT NULL,
    work_email character varying(200) NOT NULL
);


--
-- Name: expense_categories; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.expense_categories (
    claim_limit numeric(12,2),
    is_active boolean NOT NULL,
    requires_receipt boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    code character varying(32) NOT NULL,
    name character varying(120) NOT NULL
);


--
-- Name: expense_claims; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.expense_claims (
    currency_code character varying(3) NOT NULL,
    total_amount numeric(14,2) NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    finance_decided_at_utc timestamp(6) with time zone,
    manager_decided_at_utc timestamp(6) with time zone,
    reimbursed_at_utc timestamp(6) with time zone,
    row_version bigint NOT NULL,
    submitted_at_utc timestamp(6) with time zone,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    employee_id uuid NOT NULL,
    finance_decided_by_user_id uuid,
    id uuid NOT NULL,
    manager_decided_by_user_id uuid,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    status character varying(24) NOT NULL,
    payment_reference character varying(120),
    title character varying(200) NOT NULL,
    decision_comments character varying(500),
    CONSTRAINT expense_claims_status_check CHECK (((status)::text = ANY ((ARRAY['Draft'::character varying, 'Submitted'::character varying, 'ManagerApproved'::character varying, 'Approved'::character varying, 'Rejected'::character varying, 'Reimbursed'::character varying, 'Cancelled'::character varying])::text[])))
);


--
-- Name: expense_items; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.expense_items (
    amount numeric(12,2) NOT NULL,
    expense_date date NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    expense_category_id uuid NOT NULL,
    expense_claim_id uuid NOT NULL,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    receipt_content_type character varying(120),
    description character varying(500) NOT NULL,
    receipt_storage_key character varying(500),
    receipt_file_name character varying(255)
);


--
-- Name: goals; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.goals (
    progress_percent integer NOT NULL,
    target_date date,
    weight_percent integer NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    employee_id uuid NOT NULL,
    id uuid NOT NULL,
    review_cycle_id uuid,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    status character varying(24) NOT NULL,
    title character varying(200) NOT NULL,
    description character varying(2000),
    CONSTRAINT goals_status_check CHECK (((status)::text = ANY ((ARRAY['NotStarted'::character varying, 'InProgress'::character varying, 'Completed'::character varying, 'Cancelled'::character varying])::text[])))
);


--
-- Name: headcount_plans; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.headcount_plans (
    budget_amount numeric(16,2),
    plan_year integer NOT NULL,
    planned_headcount integer NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    branch_id uuid,
    created_by_user_id uuid,
    department_id uuid NOT NULL,
    designation_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    notes character varying(1000)
);


--
-- Name: helpdesk_categories; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.helpdesk_categories (
    is_active boolean NOT NULL,
    sla_hours integer NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    code character varying(32) NOT NULL,
    name character varying(120) NOT NULL
);


--
-- Name: helpdesk_comments; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.helpdesk_comments (
    is_internal boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    posted_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    author_user_id uuid,
    created_by_user_id uuid,
    helpdesk_ticket_id uuid NOT NULL,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    body character varying(4000) NOT NULL
);


--
-- Name: helpdesk_tickets; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.helpdesk_tickets (
    created_at_utc timestamp(6) with time zone NOT NULL,
    due_at_utc timestamp(6) with time zone NOT NULL,
    resolved_at_utc timestamp(6) with time zone,
    row_version bigint NOT NULL,
    ticket_number bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    assignee_user_id uuid,
    created_by_user_id uuid,
    helpdesk_category_id uuid NOT NULL,
    id uuid NOT NULL,
    requester_employee_id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    priority character varying(24) NOT NULL,
    status character varying(24) NOT NULL,
    subject character varying(200) NOT NULL,
    description character varying(4000) NOT NULL,
    CONSTRAINT helpdesk_tickets_priority_check CHECK (((priority)::text = ANY ((ARRAY['Low'::character varying, 'Medium'::character varying, 'High'::character varying, 'Urgent'::character varying])::text[]))),
    CONSTRAINT helpdesk_tickets_status_check CHECK (((status)::text = ANY ((ARRAY['Open'::character varying, 'InProgress'::character varying, 'WaitingOnEmployee'::character varying, 'Resolved'::character varying, 'Closed'::character varying])::text[])))
);


--
-- Name: holiday_calendars; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.holiday_calendars (
    calendar_year integer NOT NULL,
    is_active boolean NOT NULL,
    is_default boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    state_id uuid,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    scope_type character varying(24) NOT NULL,
    name character varying(150) NOT NULL,
    CONSTRAINT ck_holiday_calendar_state_scope CHECK (((((scope_type)::text = 'StateWise'::text) AND (state_id IS NOT NULL)) OR (((scope_type)::text <> 'StateWise'::text) AND (state_id IS NULL)))),
    CONSTRAINT holiday_calendars_scope_type_check CHECK (((scope_type)::text = ANY ((ARRAY['CompanyWide'::character varying, 'StateWise'::character varying, 'BranchWise'::character varying])::text[])))
);


--
-- Name: holidays; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.holidays (
    holiday_date date NOT NULL,
    is_optional boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    holiday_calendar_id uuid NOT NULL,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    name character varying(150) NOT NULL,
    description character varying(400)
);


--
-- Name: interviews; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.interviews (
    duration_minutes integer NOT NULL,
    rating integer,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    scheduled_at_utc timestamp(6) with time zone NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    interviewer_employee_id uuid NOT NULL,
    job_application_id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    mode character varying(24) NOT NULL,
    result character varying(24) NOT NULL,
    round_name character varying(120) NOT NULL,
    location character varying(500),
    feedback character varying(4000),
    CONSTRAINT interviews_mode_check CHECK (((mode)::text = ANY ((ARRAY['InPerson'::character varying, 'Video'::character varying, 'Phone'::character varying])::text[]))),
    CONSTRAINT interviews_result_check CHECK (((result)::text = ANY ((ARRAY['Pending'::character varying, 'Passed'::character varying, 'Failed'::character varying, 'NoShow'::character varying])::text[])))
);


--
-- Name: job_applications; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.job_applications (
    applied_on date NOT NULL,
    offered_annual_ctc numeric(14,2),
    offered_joining_date date,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    candidate_id uuid NOT NULL,
    created_by_user_id uuid,
    hired_employee_id uuid,
    id uuid NOT NULL,
    job_opening_id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    offer_status character varying(24) NOT NULL,
    stage character varying(24) NOT NULL,
    rejection_reason character varying(500),
    CONSTRAINT job_applications_offer_status_check CHECK (((offer_status)::text = ANY ((ARRAY['NotExtended'::character varying, 'Extended'::character varying, 'Accepted'::character varying, 'Declined'::character varying])::text[]))),
    CONSTRAINT job_applications_stage_check CHECK (((stage)::text = ANY ((ARRAY['Applied'::character varying, 'Screening'::character varying, 'Interview'::character varying, 'Offer'::character varying, 'Hired'::character varying, 'Rejected'::character varying, 'Withdrawn'::character varying])::text[])))
);


--
-- Name: job_openings; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.job_openings (
    positions integer NOT NULL,
    target_date date,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    branch_id uuid NOT NULL,
    created_by_user_id uuid,
    department_id uuid NOT NULL,
    designation_id uuid NOT NULL,
    hiring_manager_employee_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    employment_type character varying(24) NOT NULL,
    status character varying(24) NOT NULL,
    code character varying(32) NOT NULL,
    title character varying(150) NOT NULL,
    description character varying(4000),
    CONSTRAINT job_openings_employment_type_check CHECK (((employment_type)::text = ANY ((ARRAY['FullTime'::character varying, 'PartTime'::character varying, 'Contract'::character varying, 'Intern'::character varying])::text[]))),
    CONSTRAINT job_openings_status_check CHECK (((status)::text = ANY ((ARRAY['Draft'::character varying, 'Open'::character varying, 'OnHold'::character varying, 'Closed'::character varying, 'Filled'::character varying])::text[])))
);


--
-- Name: knowledge_articles; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.knowledge_articles (
    is_published boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    category character varying(120),
    title character varying(200) NOT NULL,
    content character varying(8000) NOT NULL
);


--
-- Name: late_arrival_escalations; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.late_arrival_escalations (
    late_count integer NOT NULL,
    monthly_limit integer NOT NULL,
    year_month character varying(7) NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    escalated_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    employee_id uuid NOT NULL,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid
);


--
-- Name: leave_applications; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.leave_applications (
    counts_holidays boolean NOT NULL,
    counts_weekly_offs boolean NOT NULL,
    from_date date NOT NULL,
    is_half_day boolean NOT NULL,
    to_date date NOT NULL,
    total_days numeric(5,2) NOT NULL,
    applied_at_utc timestamp(6) with time zone NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    employee_id uuid NOT NULL,
    id uuid NOT NULL,
    leave_type_id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    status character varying(32) NOT NULL,
    supporting_document_name character varying(260),
    reason character varying(600) NOT NULL,
    CONSTRAINT leave_applications_status_check CHECK (((status)::text = ANY ((ARRAY['PendingManager'::character varying, 'PendingHr'::character varying, 'Approved'::character varying, 'Rejected'::character varying, 'Cancelled'::character varying])::text[])))
);


--
-- Name: leave_approvals; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.leave_approvals (
    approval_level integer NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    decided_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    approver_user_id uuid NOT NULL,
    created_by_user_id uuid,
    id uuid NOT NULL,
    leave_application_id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    decision character varying(24) NOT NULL,
    comments character varying(500),
    CONSTRAINT leave_approvals_decision_check CHECK (((decision)::text = ANY ((ARRAY['Approved'::character varying, 'Rejected'::character varying])::text[])))
);


--
-- Name: leave_policies; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.leave_policies (
    allow_cancellation_after_approval boolean NOT NULL,
    allow_half_day boolean NOT NULL,
    allow_negative_balance boolean NOT NULL,
    annual_entitlement numeric(5,2) NOT NULL,
    count_holidays_as_leave boolean NOT NULL,
    count_weekly_offs_as_leave boolean NOT NULL,
    max_carry_forward numeric(5,2) NOT NULL,
    min_notice_days integer NOT NULL,
    require_confirmed_probation boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    leave_type_id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    accrual_frequency character varying(24) NOT NULL,
    applicable_employment_type character varying(24),
    approval_levels character varying(24),
    name character varying(150) NOT NULL,
    CONSTRAINT leave_policies_accrual_frequency_check CHECK (((accrual_frequency)::text = ANY ((ARRAY['Annual'::character varying, 'Monthly'::character varying])::text[]))),
    CONSTRAINT leave_policies_applicable_employment_type_check CHECK (((applicable_employment_type)::text = ANY ((ARRAY['FullTime'::character varying, 'PartTime'::character varying, 'Contract'::character varying, 'Intern'::character varying])::text[]))),
    CONSTRAINT leave_policies_approval_levels_check CHECK (((approval_levels)::text = ANY ((ARRAY['ManagerOnly'::character varying, 'ManagerThenHr'::character varying, 'HrOnly'::character varying])::text[])))
);


--
-- Name: leave_transactions; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.leave_transactions (
    balance_after numeric(6,2) NOT NULL,
    days numeric(6,2) NOT NULL,
    accrual_period character varying(7),
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    employee_id uuid NOT NULL,
    id uuid NOT NULL,
    leave_application_id uuid,
    leave_type_id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    transaction_type character varying(32) NOT NULL,
    notes character varying(400),
    CONSTRAINT leave_transactions_transaction_type_check CHECK (((transaction_type)::text = ANY ((ARRAY['Accrual'::character varying, 'CarryForward'::character varying, 'Hold'::character varying, 'Debit'::character varying, 'ReleaseHold'::character varying, 'Reversal'::character varying, 'ManualAdjustment'::character varying])::text[])))
);


--
-- Name: leave_types; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.leave_types (
    is_active boolean NOT NULL,
    is_paid boolean NOT NULL,
    requires_document boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    code character varying(32) NOT NULL,
    name character varying(120) NOT NULL
);


--
-- Name: notification_recipients; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.notification_recipients (
    in_app boolean NOT NULL,
    is_read boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    email_attempted_at_utc timestamp(6) with time zone,
    read_at_utc timestamp(6) with time zone,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    email_status character varying(16) NOT NULL,
    id uuid NOT NULL,
    notification_id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    user_id uuid NOT NULL,
    email_error character varying(500),
    CONSTRAINT notification_recipients_email_status_check CHECK (((email_status)::text = ANY ((ARRAY['NotRequested'::character varying, 'Pending'::character varying, 'Sent'::character varying, 'Failed'::character varying])::text[])))
);


--
-- Name: notification_settings; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.notification_settings (
    email_enabled boolean NOT NULL,
    in_app_enabled boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    event_type character varying(48) NOT NULL,
    CONSTRAINT notification_settings_event_type_check CHECK (((event_type)::text = ANY ((ARRAY['LeaveSubmitted'::character varying, 'LeaveApproved'::character varying, 'LeaveRejected'::character varying, 'LeaveCancelled'::character varying, 'RegularizationSubmitted'::character varying, 'RegularizationReviewed'::character varying, 'MissingPunch'::character varying, 'LateArrivalLimitExceeded'::character varying, 'Announcement'::character varying, 'HrUpdate'::character varying, 'BiometricSyncFailed'::character varying, 'PayslipPublished'::character varying, 'ExpenseSubmitted'::character varying, 'ExpenseDecided'::character varying, 'InterviewScheduled'::character varying, 'ApplicationStageChanged'::character varying, 'ReviewCycleLaunched'::character varying, 'ReviewSubmitted'::character varying, 'GoalAssigned'::character varying, 'TrainingEnrollmentChanged'::character varying, 'AssetAssigned'::character varying, 'HelpdeskTicketUpdated'::character varying])::text[])))
);


--
-- Name: notifications; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.notifications (
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    event_type character varying(64) NOT NULL,
    reference_entity character varying(64),
    reference_id character varying(64),
    title character varying(200) NOT NULL,
    message character varying(1000) NOT NULL
);


--
-- Name: organization_hierarchy; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.organization_hierarchy (
    effective_from date NOT NULL,
    effective_to date,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    branch_id uuid NOT NULL,
    created_by_user_id uuid,
    department_id uuid NOT NULL,
    id uuid NOT NULL,
    manager_employee_id uuid,
    parent_node_id uuid,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid
);


--
-- Name: payroll_runs; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.payroll_runs (
    employee_count integer NOT NULL,
    payroll_month integer NOT NULL,
    payroll_year integer NOT NULL,
    period_end date NOT NULL,
    period_start date NOT NULL,
    total_deductions numeric(16,2) NOT NULL,
    total_gross numeric(16,2) NOT NULL,
    total_net numeric(16,2) NOT NULL,
    approved_at_utc timestamp(6) with time zone,
    calculated_at_utc timestamp(6) with time zone,
    created_at_utc timestamp(6) with time zone NOT NULL,
    disbursed_at_utc timestamp(6) with time zone,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    approved_by_user_id uuid,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    status character varying(24) NOT NULL,
    payment_reference character varying(120),
    notes character varying(500),
    CONSTRAINT payroll_runs_status_check CHECK (((status)::text = ANY ((ARRAY['Draft'::character varying, 'Calculated'::character varying, 'Approved'::character varying, 'Disbursed'::character varying])::text[])))
);


--
-- Name: payroll_settings; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.payroll_settings (
    currency_code character varying(3) NOT NULL,
    exception_days_payable boolean NOT NULL,
    fixed_days_per_month integer NOT NULL,
    half_day_lop_fraction numeric(4,2) NOT NULL,
    unrecorded_days_payable boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    pay_day_basis character varying(24) NOT NULL,
    CONSTRAINT payroll_settings_pay_day_basis_check CHECK (((pay_day_basis)::text = ANY ((ARRAY['CalendarDays'::character varying, 'FixedDays'::character varying])::text[])))
);


--
-- Name: payslip_lines; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.payslip_lines (
    amount numeric(14,2) NOT NULL,
    sort_order integer NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    payslip_id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    component_type character varying(24) NOT NULL,
    component_code character varying(32) NOT NULL,
    component_name character varying(120) NOT NULL,
    CONSTRAINT payslip_lines_component_type_check CHECK (((component_type)::text = ANY ((ARRAY['Earning'::character varying, 'Deduction'::character varying])::text[])))
);


--
-- Name: payslips; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.payslips (
    deductions_amount numeric(14,2) NOT NULL,
    gross_amount numeric(14,2) NOT NULL,
    lop_days numeric(5,2) NOT NULL,
    monthly_ctc numeric(14,2) NOT NULL,
    net_amount numeric(14,2) NOT NULL,
    payable_days numeric(5,2) NOT NULL,
    period_days numeric(5,2) NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    employee_id uuid NOT NULL,
    id uuid NOT NULL,
    payroll_run_id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    employee_code character varying(40) NOT NULL,
    department_name character varying(150),
    designation_name character varying(150),
    salary_structure_name character varying(150) NOT NULL,
    employee_name character varying(200) NOT NULL,
    warnings character varying(1000)
);


--
-- Name: performance_reviews; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.performance_reviews (
    manager_rating integer,
    self_rating integer,
    created_at_utc timestamp(6) with time zone NOT NULL,
    manager_submitted_at_utc timestamp(6) with time zone,
    row_version bigint NOT NULL,
    self_submitted_at_utc timestamp(6) with time zone,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    employee_id uuid NOT NULL,
    id uuid NOT NULL,
    review_cycle_id uuid NOT NULL,
    reviewer_employee_id uuid,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    status character varying(24) NOT NULL,
    manager_comments character varying(4000),
    self_comments character varying(4000),
    CONSTRAINT performance_reviews_status_check CHECK (((status)::text = ANY ((ARRAY['PendingSelf'::character varying, 'PendingManager'::character varying, 'Completed'::character varying])::text[])))
);


--
-- Name: permissions; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.permissions (
    row_version bigint NOT NULL,
    id uuid NOT NULL,
    module character varying(80) NOT NULL,
    code character varying(120) NOT NULL,
    description character varying(300)
);


--
-- Name: platform_settings; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.platform_settings (
    lockout_minutes integer NOT NULL,
    max_failed_logins integer NOT NULL,
    password_max_length integer NOT NULL,
    password_min_length integer NOT NULL,
    password_require_digit boolean NOT NULL,
    password_require_lowercase boolean NOT NULL,
    password_require_special boolean NOT NULL,
    password_require_uppercase boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    updated_by_user_id uuid,
    default_country character varying(64) NOT NULL,
    default_time_zone_id character varying(64) NOT NULL,
    CONSTRAINT ck_password_length_order CHECK ((password_min_length <= password_max_length))
);


--
-- Name: raw_punch_logs; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.raw_punch_logs (
    is_valid_sequence boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    punch_local_time timestamp(6) without time zone NOT NULL,
    punch_timestamp_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    batch_sync_log_id uuid,
    biometric_machine_id uuid,
    created_by_user_id uuid,
    employee_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    event_type character varying(24) NOT NULL,
    biometric_employee_code character varying(64) NOT NULL,
    source character varying(64) NOT NULL,
    deduplication_hash character varying(128) NOT NULL,
    validation_message character varying(400),
    CONSTRAINT raw_punch_logs_event_type_check CHECK (((event_type)::text = ANY ((ARRAY['In'::character varying, 'Out'::character varying, 'BreakOut'::character varying, 'BreakIn'::character varying])::text[])))
);


--
-- Name: refresh_tokens; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.refresh_tokens (
    created_at_utc timestamp(6) with time zone NOT NULL,
    expires_at_utc timestamp(6) with time zone NOT NULL,
    revoked_at_utc timestamp(6) with time zone,
    row_version bigint NOT NULL,
    id uuid NOT NULL,
    tenant_id uuid,
    user_id uuid NOT NULL,
    replaced_by_token_hash character varying(200),
    token_hash character varying(200) NOT NULL
);


--
-- Name: review_cycles; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.review_cycles (
    manager_review_due date NOT NULL,
    period_end date NOT NULL,
    period_start date NOT NULL,
    rating_scale_max integer NOT NULL,
    self_review_due date NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    status character varying(24) NOT NULL,
    name character varying(150) NOT NULL,
    CONSTRAINT review_cycles_status_check CHECK (((status)::text = ANY ((ARRAY['Draft'::character varying, 'Active'::character varying, 'Closed'::character varying])::text[])))
);


--
-- Name: role_permissions; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.role_permissions (
    row_version bigint NOT NULL,
    id uuid NOT NULL,
    permission_id uuid NOT NULL,
    role_id uuid NOT NULL
);


--
-- Name: roles; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.roles (
    is_system_role boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid,
    updated_by_user_id uuid,
    name character varying(100) NOT NULL,
    description character varying(300)
);


--
-- Name: salary_components; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.salary_components (
    calculation_value numeric(14,4) NOT NULL,
    is_prorated boolean NOT NULL,
    sort_order integer NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    salary_structure_id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    component_type character varying(24) NOT NULL,
    base_component_code character varying(32),
    calculation character varying(32) NOT NULL,
    code character varying(32) NOT NULL,
    name character varying(120) NOT NULL,
    CONSTRAINT salary_components_calculation_check CHECK (((calculation)::text = ANY ((ARRAY['Fixed'::character varying, 'PercentOfCtc'::character varying, 'PercentOfComponent'::character varying, 'Remainder'::character varying])::text[]))),
    CONSTRAINT salary_components_component_type_check CHECK (((component_type)::text = ANY ((ARRAY['Earning'::character varying, 'Deduction'::character varying])::text[])))
);


--
-- Name: salary_structures; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.salary_structures (
    is_active boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    code character varying(32) NOT NULL,
    name character varying(150) NOT NULL,
    description character varying(400)
);


--
-- Name: shedlock; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.shedlock (
    name character varying(64) NOT NULL,
    lock_until timestamp with time zone NOT NULL,
    locked_at timestamp with time zone NOT NULL,
    locked_by character varying(255) NOT NULL
);


--
-- Name: shift_assignment_history; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.shift_assignment_history (
    effective_from date NOT NULL,
    effective_to date,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    employee_id uuid,
    id uuid NOT NULL,
    rotation_id uuid,
    shift_id uuid,
    target_entity_id uuid,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    assignment_level character varying(32) NOT NULL,
    action character varying(64) NOT NULL,
    CONSTRAINT shift_assignment_history_assignment_level_check CHECK (((assignment_level)::text = ANY ((ARRAY['Company'::character varying, 'Branch'::character varying, 'Department'::character varying, 'Employee'::character varying])::text[])))
);


--
-- Name: shift_policies; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.shift_policies (
    absent_below_hours numeric(5,2),
    allow_multiple_breaks boolean NOT NULL,
    deduct_break_if_no_break_punch boolean NOT NULL,
    early_departure_grace_minutes integer NOT NULL,
    early_half_day_after_minutes integer,
    early_punch_window_minutes integer NOT NULL,
    full_day_min_hours numeric(5,2),
    grace_period_minutes integer,
    half_day_min_hours numeric(5,2),
    is_default boolean NOT NULL,
    late_half_day_after_minutes integer,
    max_shift_span_hours integer NOT NULL,
    monthly_late_limit integer,
    overtime_threshold_hours numeric(5,2),
    punches_override_non_working_day boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    short_day_status character varying(32) NOT NULL,
    name character varying(150) NOT NULL,
    CONSTRAINT shift_policies_short_day_status_check CHECK (((short_day_status)::text = ANY ((ARRAY['HalfDay'::character varying, 'Absent'::character varying, 'AttendanceException'::character varying])::text[])))
);


--
-- Name: shift_rotation_slots; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.shift_rotation_slots (
    slot_index integer NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    rotation_id uuid NOT NULL,
    shift_id uuid,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid
);


--
-- Name: shift_rotations; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.shift_rotations (
    anchor_date date NOT NULL,
    is_active boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    code character varying(32) NOT NULL,
    name character varying(150) NOT NULL
);


--
-- Name: shifts; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.shifts (
    break_duration_minutes integer NOT NULL,
    end_time time(0) without time zone NOT NULL,
    expected_working_hours numeric(5,2) NOT NULL,
    grace_period_minutes integer NOT NULL,
    is_active boolean NOT NULL,
    is_overnight boolean NOT NULL,
    min_hours_absent_threshold numeric(5,2) NOT NULL,
    min_hours_full_day numeric(5,2) NOT NULL,
    min_hours_half_day numeric(5,2) NOT NULL,
    start_time time(0) without time zone NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    code character varying(32) NOT NULL,
    name character varying(150) NOT NULL
);


--
-- Name: states; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.states (
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    code character varying(16) NOT NULL,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    country character varying(80) NOT NULL,
    name character varying(120) NOT NULL
);


--
-- Name: tenant_configuration_history; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.tenant_configuration_history (
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    section character varying(100) NOT NULL,
    change_reason character varying(300),
    new_json text NOT NULL,
    previous_json text NOT NULL,
    CONSTRAINT ck_tenant_history_new_json CHECK ((jsonb_typeof((new_json)::jsonb) IS NOT NULL)),
    CONSTRAINT ck_tenant_history_previous_json CHECK (((previous_json IS NULL) OR (jsonb_typeof((previous_json)::jsonb) IS NOT NULL)))
);


--
-- Name: tenants; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.tenants (
    is_active boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    updated_by_user_id uuid,
    phone character varying(32),
    tenant_code character varying(32) NOT NULL,
    time_zone_id character varying(64) NOT NULL,
    registration_number character varying(100),
    company_name character varying(200) NOT NULL,
    primary_email character varying(200) NOT NULL,
    legal_name character varying(250),
    address character varying(500)
);


--
-- Name: training_courses; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.training_courses (
    duration_hours numeric(6,2) NOT NULL,
    is_active boolean NOT NULL,
    is_mandatory boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    code character varying(32) NOT NULL,
    category character varying(120),
    title character varying(200) NOT NULL,
    description character varying(4000)
);


--
-- Name: training_enrollments; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.training_enrollments (
    completed_on date,
    score numeric(5,2),
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    employee_id uuid NOT NULL,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    training_session_id uuid NOT NULL,
    updated_by_user_id uuid,
    status character varying(24) NOT NULL,
    feedback character varying(2000),
    CONSTRAINT training_enrollments_status_check CHECK (((status)::text = ANY ((ARRAY['Enrolled'::character varying, 'Attended'::character varying, 'Completed'::character varying, 'NoShow'::character varying, 'Cancelled'::character varying])::text[])))
);


--
-- Name: training_sessions; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.training_sessions (
    capacity integer NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    ends_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    starts_at_utc timestamp(6) with time zone NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    tenant_id uuid NOT NULL,
    training_course_id uuid NOT NULL,
    updated_by_user_id uuid,
    delivery_mode character varying(24) NOT NULL,
    status character varying(24) NOT NULL,
    trainer character varying(200) NOT NULL,
    location character varying(500),
    CONSTRAINT training_sessions_delivery_mode_check CHECK (((delivery_mode)::text = ANY ((ARRAY['Classroom'::character varying, 'Virtual'::character varying, 'SelfPaced'::character varying])::text[]))),
    CONSTRAINT training_sessions_status_check CHECK (((status)::text = ANY ((ARRAY['Scheduled'::character varying, 'Completed'::character varying, 'Cancelled'::character varying])::text[])))
);


--
-- Name: user_roles; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.user_roles (
    row_version bigint NOT NULL,
    id uuid NOT NULL,
    role_id uuid NOT NULL,
    tenant_id uuid,
    user_id uuid NOT NULL
);


--
-- Name: users; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.users (
    failed_login_attempts integer NOT NULL,
    is_active boolean NOT NULL,
    is_locked boolean NOT NULL,
    must_change_password boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    last_login_at_utc timestamp(6) with time zone,
    lockout_until_utc timestamp(6) with time zone,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    employee_id uuid,
    id uuid NOT NULL,
    tenant_id uuid,
    updated_by_user_id uuid,
    email character varying(200) NOT NULL,
    full_name character varying(200) NOT NULL,
    password_hash character varying(500) NOT NULL
);


--
-- Name: weekly_off_configurations; Type: TABLE; Schema: hrm; Owner: -
--

CREATE TABLE hrm.weekly_off_configurations (
    friday_off boolean NOT NULL,
    monday_off boolean NOT NULL,
    saturday_off boolean NOT NULL,
    sunday_off boolean NOT NULL,
    thursday_off boolean NOT NULL,
    tuesday_off boolean NOT NULL,
    wednesday_off boolean NOT NULL,
    created_at_utc timestamp(6) with time zone NOT NULL,
    row_version bigint NOT NULL,
    updated_at_utc timestamp(6) with time zone,
    created_by_user_id uuid,
    id uuid NOT NULL,
    scope_entity_id uuid,
    tenant_id uuid NOT NULL,
    updated_by_user_id uuid,
    alternate_saturday_pattern character varying(32) NOT NULL,
    scope_level character varying(32) NOT NULL,
    CONSTRAINT ck_weekly_off_scope_target CHECK (((((scope_level)::text = 'Company'::text) AND (scope_entity_id IS NULL)) OR (((scope_level)::text <> 'Company'::text) AND (scope_entity_id IS NOT NULL)))),
    CONSTRAINT weekly_off_configurations_alternate_saturday_pattern_check CHECK (((alternate_saturday_pattern)::text = ANY ((ARRAY['None'::character varying, 'SecondAndFourth'::character varying, 'OddSaturdays'::character varying])::text[]))),
    CONSTRAINT weekly_off_configurations_scope_level_check CHECK (((scope_level)::text = ANY ((ARRAY['Company'::character varying, 'Branch'::character varying, 'Department'::character varying, 'Employee'::character varying])::text[])))
);


--
-- Name: announcement_targets announcement_targets_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.announcement_targets
    ADD CONSTRAINT announcement_targets_pkey PRIMARY KEY (id);


--
-- Name: announcements announcements_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.announcements
    ADD CONSTRAINT announcements_pkey PRIMARY KEY (id);


--
-- Name: application_stage_changes application_stage_changes_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.application_stage_changes
    ADD CONSTRAINT application_stage_changes_pkey PRIMARY KEY (id);


--
-- Name: asset_assignments asset_assignments_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.asset_assignments
    ADD CONSTRAINT asset_assignments_pkey PRIMARY KEY (id);


--
-- Name: asset_categories asset_categories_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.asset_categories
    ADD CONSTRAINT asset_categories_pkey PRIMARY KEY (id);


--
-- Name: assets assets_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.assets
    ADD CONSTRAINT assets_pkey PRIMARY KEY (id);


--
-- Name: assistant_exchanges assistant_exchanges_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.assistant_exchanges
    ADD CONSTRAINT assistant_exchanges_pkey PRIMARY KEY (id);


--
-- Name: attendance_adjustments attendance_adjustments_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_adjustments
    ADD CONSTRAINT attendance_adjustments_pkey PRIMARY KEY (id);


--
-- Name: attendance_details attendance_details_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_details
    ADD CONSTRAINT attendance_details_pkey PRIMARY KEY (id);


--
-- Name: attendance_records attendance_records_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_records
    ADD CONSTRAINT attendance_records_pkey PRIMARY KEY (id);


--
-- Name: attendance_records attendance_records_tenant_id_employee_id_attendance_date_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_records
    ADD CONSTRAINT attendance_records_tenant_id_employee_id_attendance_date_key UNIQUE (tenant_id, employee_id, attendance_date);


--
-- Name: attendance_regularization_requests attendance_regularization_requests_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_regularization_requests
    ADD CONSTRAINT attendance_regularization_requests_pkey PRIMARY KEY (id);


--
-- Name: audit_logs audit_logs_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.audit_logs
    ADD CONSTRAINT audit_logs_pkey PRIMARY KEY (id);


--
-- Name: biometric_api_configurations biometric_api_configurations_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.biometric_api_configurations
    ADD CONSTRAINT biometric_api_configurations_pkey PRIMARY KEY (id);


--
-- Name: biometric_api_configurations biometric_api_configurations_tenant_id_name_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.biometric_api_configurations
    ADD CONSTRAINT biometric_api_configurations_tenant_id_name_key UNIQUE (tenant_id, name);


--
-- Name: biometric_machines biometric_machines_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.biometric_machines
    ADD CONSTRAINT biometric_machines_pkey PRIMARY KEY (id);


--
-- Name: biometric_machines biometric_machines_tenant_id_device_code_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.biometric_machines
    ADD CONSTRAINT biometric_machines_tenant_id_device_code_key UNIQUE (tenant_id, device_code);


--
-- Name: biometric_sync_logs biometric_sync_logs_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.biometric_sync_logs
    ADD CONSTRAINT biometric_sync_logs_pkey PRIMARY KEY (id);


--
-- Name: branch_holiday_mappings branch_holiday_mappings_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.branch_holiday_mappings
    ADD CONSTRAINT branch_holiday_mappings_pkey PRIMARY KEY (id);


--
-- Name: branch_holiday_mappings branch_holiday_mappings_tenant_id_branch_id_holiday_calenda_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.branch_holiday_mappings
    ADD CONSTRAINT branch_holiday_mappings_tenant_id_branch_id_holiday_calenda_key UNIQUE (tenant_id, branch_id, holiday_calendar_id);


--
-- Name: branch_shift_assignments branch_shift_assignments_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.branch_shift_assignments
    ADD CONSTRAINT branch_shift_assignments_pkey PRIMARY KEY (id);


--
-- Name: branches branches_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.branches
    ADD CONSTRAINT branches_pkey PRIMARY KEY (id);


--
-- Name: branches branches_tenant_id_branch_code_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.branches
    ADD CONSTRAINT branches_tenant_id_branch_code_key UNIQUE (tenant_id, branch_code);


--
-- Name: candidates candidates_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.candidates
    ADD CONSTRAINT candidates_pkey PRIMARY KEY (id);


--
-- Name: company_default_shift company_default_shift_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.company_default_shift
    ADD CONSTRAINT company_default_shift_pkey PRIMARY KEY (id);


--
-- Name: company_events company_events_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.company_events
    ADD CONSTRAINT company_events_pkey PRIMARY KEY (id);


--
-- Name: company_settings company_settings_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.company_settings
    ADD CONSTRAINT company_settings_pkey PRIMARY KEY (id);


--
-- Name: department_shift_assignments department_shift_assignments_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.department_shift_assignments
    ADD CONSTRAINT department_shift_assignments_pkey PRIMARY KEY (id);


--
-- Name: departments departments_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.departments
    ADD CONSTRAINT departments_pkey PRIMARY KEY (id);


--
-- Name: departments departments_tenant_id_code_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.departments
    ADD CONSTRAINT departments_tenant_id_code_key UNIQUE (tenant_id, code);


--
-- Name: designations designations_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.designations
    ADD CONSTRAINT designations_pkey PRIMARY KEY (id);


--
-- Name: designations designations_tenant_id_code_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.designations
    ADD CONSTRAINT designations_tenant_id_code_key UNIQUE (tenant_id, code);


--
-- Name: employee_documents employee_documents_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_documents
    ADD CONSTRAINT employee_documents_pkey PRIMARY KEY (id);


--
-- Name: employee_employment_details employee_employment_details_employee_id_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_employment_details
    ADD CONSTRAINT employee_employment_details_employee_id_key UNIQUE (employee_id);


--
-- Name: employee_employment_details employee_employment_details_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_employment_details
    ADD CONSTRAINT employee_employment_details_pkey PRIMARY KEY (id);


--
-- Name: employee_holiday_assignments employee_holiday_assignments_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_holiday_assignments
    ADD CONSTRAINT employee_holiday_assignments_pkey PRIMARY KEY (id);


--
-- Name: employee_holiday_assignments employee_holiday_assignments_tenant_id_employee_id_holiday__key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_holiday_assignments
    ADD CONSTRAINT employee_holiday_assignments_tenant_id_employee_id_holiday__key UNIQUE (tenant_id, employee_id, holiday_id);


--
-- Name: employee_leave_balances employee_leave_balances_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_leave_balances
    ADD CONSTRAINT employee_leave_balances_pkey PRIMARY KEY (id);


--
-- Name: employee_leave_balances employee_leave_balances_tenant_id_employee_id_leave_type_id_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_leave_balances
    ADD CONSTRAINT employee_leave_balances_tenant_id_employee_id_leave_type_id_key UNIQUE (tenant_id, employee_id, leave_type_id, leave_year);


--
-- Name: employee_personal_details employee_personal_details_employee_id_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_personal_details
    ADD CONSTRAINT employee_personal_details_employee_id_key UNIQUE (employee_id);


--
-- Name: employee_personal_details employee_personal_details_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_personal_details
    ADD CONSTRAINT employee_personal_details_pkey PRIMARY KEY (id);


--
-- Name: employee_reporting_history employee_reporting_history_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_reporting_history
    ADD CONSTRAINT employee_reporting_history_pkey PRIMARY KEY (id);


--
-- Name: employee_salary_details employee_salary_details_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_salary_details
    ADD CONSTRAINT employee_salary_details_pkey PRIMARY KEY (id);


--
-- Name: employee_shift_assignments employee_shift_assignments_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_shift_assignments
    ADD CONSTRAINT employee_shift_assignments_pkey PRIMARY KEY (id);


--
-- Name: employee_status_history employee_status_history_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_status_history
    ADD CONSTRAINT employee_status_history_pkey PRIMARY KEY (id);


--
-- Name: employees employees_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employees
    ADD CONSTRAINT employees_pkey PRIMARY KEY (id);


--
-- Name: branch_shift_assignments ex_branch_shift_dates; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.branch_shift_assignments
    ADD CONSTRAINT ex_branch_shift_dates EXCLUDE USING gist (tenant_id WITH =, branch_id WITH =, daterange(effective_from, COALESCE((effective_to + 1), 'infinity'::date), '[)'::text) WITH &&) WHERE (is_active) DEFERRABLE INITIALLY DEFERRED;


--
-- Name: company_default_shift ex_company_shift_dates; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.company_default_shift
    ADD CONSTRAINT ex_company_shift_dates EXCLUDE USING gist (tenant_id WITH =, daterange(effective_from, COALESCE((effective_to + 1), 'infinity'::date), '[)'::text) WITH &&) WHERE (is_active) DEFERRABLE INITIALLY DEFERRED;


--
-- Name: department_shift_assignments ex_department_shift_dates; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.department_shift_assignments
    ADD CONSTRAINT ex_department_shift_dates EXCLUDE USING gist (tenant_id WITH =, department_id WITH =, daterange(effective_from, COALESCE((effective_to + 1), 'infinity'::date), '[)'::text) WITH &&) WHERE (is_active) DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_shift_assignments ex_employee_shift_dates; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_shift_assignments
    ADD CONSTRAINT ex_employee_shift_dates EXCLUDE USING gist (tenant_id WITH =, employee_id WITH =, daterange(effective_from, COALESCE((effective_to + 1), 'infinity'::date), '[)'::text) WITH &&) WHERE (is_active) DEFERRABLE INITIALLY DEFERRED;


--
-- Name: expense_categories expense_categories_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.expense_categories
    ADD CONSTRAINT expense_categories_pkey PRIMARY KEY (id);


--
-- Name: expense_claims expense_claims_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.expense_claims
    ADD CONSTRAINT expense_claims_pkey PRIMARY KEY (id);


--
-- Name: expense_items expense_items_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.expense_items
    ADD CONSTRAINT expense_items_pkey PRIMARY KEY (id);


--
-- Name: goals goals_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.goals
    ADD CONSTRAINT goals_pkey PRIMARY KEY (id);


--
-- Name: headcount_plans headcount_plans_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.headcount_plans
    ADD CONSTRAINT headcount_plans_pkey PRIMARY KEY (id);


--
-- Name: helpdesk_categories helpdesk_categories_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.helpdesk_categories
    ADD CONSTRAINT helpdesk_categories_pkey PRIMARY KEY (id);


--
-- Name: helpdesk_comments helpdesk_comments_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.helpdesk_comments
    ADD CONSTRAINT helpdesk_comments_pkey PRIMARY KEY (id);


--
-- Name: helpdesk_tickets helpdesk_tickets_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.helpdesk_tickets
    ADD CONSTRAINT helpdesk_tickets_pkey PRIMARY KEY (id);


--
-- Name: holiday_calendars holiday_calendars_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.holiday_calendars
    ADD CONSTRAINT holiday_calendars_pkey PRIMARY KEY (id);


--
-- Name: holidays holidays_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.holidays
    ADD CONSTRAINT holidays_pkey PRIMARY KEY (id);


--
-- Name: interviews interviews_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.interviews
    ADD CONSTRAINT interviews_pkey PRIMARY KEY (id);


--
-- Name: job_applications job_applications_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.job_applications
    ADD CONSTRAINT job_applications_pkey PRIMARY KEY (id);


--
-- Name: job_openings job_openings_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.job_openings
    ADD CONSTRAINT job_openings_pkey PRIMARY KEY (id);


--
-- Name: knowledge_articles knowledge_articles_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.knowledge_articles
    ADD CONSTRAINT knowledge_articles_pkey PRIMARY KEY (id);


--
-- Name: late_arrival_escalations late_arrival_escalations_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.late_arrival_escalations
    ADD CONSTRAINT late_arrival_escalations_pkey PRIMARY KEY (id);


--
-- Name: late_arrival_escalations late_arrival_escalations_tenant_id_employee_id_year_month_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.late_arrival_escalations
    ADD CONSTRAINT late_arrival_escalations_tenant_id_employee_id_year_month_key UNIQUE (tenant_id, employee_id, year_month);


--
-- Name: leave_applications leave_applications_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_applications
    ADD CONSTRAINT leave_applications_pkey PRIMARY KEY (id);


--
-- Name: leave_approvals leave_approvals_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_approvals
    ADD CONSTRAINT leave_approvals_pkey PRIMARY KEY (id);


--
-- Name: leave_policies leave_policies_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_policies
    ADD CONSTRAINT leave_policies_pkey PRIMARY KEY (id);


--
-- Name: leave_transactions leave_transactions_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_transactions
    ADD CONSTRAINT leave_transactions_pkey PRIMARY KEY (id);


--
-- Name: leave_types leave_types_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_types
    ADD CONSTRAINT leave_types_pkey PRIMARY KEY (id);


--
-- Name: leave_types leave_types_tenant_id_code_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_types
    ADD CONSTRAINT leave_types_tenant_id_code_key UNIQUE (tenant_id, code);


--
-- Name: notification_recipients notification_recipients_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.notification_recipients
    ADD CONSTRAINT notification_recipients_pkey PRIMARY KEY (id);


--
-- Name: notification_settings notification_settings_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.notification_settings
    ADD CONSTRAINT notification_settings_pkey PRIMARY KEY (id);


--
-- Name: notification_settings notification_settings_tenant_id_event_type_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.notification_settings
    ADD CONSTRAINT notification_settings_tenant_id_event_type_key UNIQUE (tenant_id, event_type);


--
-- Name: notifications notifications_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.notifications
    ADD CONSTRAINT notifications_pkey PRIMARY KEY (id);


--
-- Name: organization_hierarchy organization_hierarchy_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.organization_hierarchy
    ADD CONSTRAINT organization_hierarchy_pkey PRIMARY KEY (id);


--
-- Name: payroll_runs payroll_runs_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.payroll_runs
    ADD CONSTRAINT payroll_runs_pkey PRIMARY KEY (id);


--
-- Name: payroll_settings payroll_settings_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.payroll_settings
    ADD CONSTRAINT payroll_settings_pkey PRIMARY KEY (id);


--
-- Name: payslip_lines payslip_lines_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.payslip_lines
    ADD CONSTRAINT payslip_lines_pkey PRIMARY KEY (id);


--
-- Name: payslips payslips_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.payslips
    ADD CONSTRAINT payslips_pkey PRIMARY KEY (id);


--
-- Name: performance_reviews performance_reviews_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.performance_reviews
    ADD CONSTRAINT performance_reviews_pkey PRIMARY KEY (id);


--
-- Name: permissions permissions_code_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.permissions
    ADD CONSTRAINT permissions_code_key UNIQUE (code);


--
-- Name: permissions permissions_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.permissions
    ADD CONSTRAINT permissions_pkey PRIMARY KEY (id);


--
-- Name: platform_settings platform_settings_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.platform_settings
    ADD CONSTRAINT platform_settings_pkey PRIMARY KEY (id);


--
-- Name: raw_punch_logs raw_punch_logs_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.raw_punch_logs
    ADD CONSTRAINT raw_punch_logs_pkey PRIMARY KEY (id);


--
-- Name: raw_punch_logs raw_punch_logs_tenant_id_deduplication_hash_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.raw_punch_logs
    ADD CONSTRAINT raw_punch_logs_tenant_id_deduplication_hash_key UNIQUE (tenant_id, deduplication_hash);


--
-- Name: refresh_tokens refresh_tokens_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.refresh_tokens
    ADD CONSTRAINT refresh_tokens_pkey PRIMARY KEY (id);


--
-- Name: refresh_tokens refresh_tokens_token_hash_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.refresh_tokens
    ADD CONSTRAINT refresh_tokens_token_hash_key UNIQUE (token_hash);


--
-- Name: review_cycles review_cycles_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.review_cycles
    ADD CONSTRAINT review_cycles_pkey PRIMARY KEY (id);


--
-- Name: role_permissions role_permissions_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.role_permissions
    ADD CONSTRAINT role_permissions_pkey PRIMARY KEY (id);


--
-- Name: role_permissions role_permissions_role_id_permission_id_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.role_permissions
    ADD CONSTRAINT role_permissions_role_id_permission_id_key UNIQUE (role_id, permission_id);


--
-- Name: roles roles_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.roles
    ADD CONSTRAINT roles_pkey PRIMARY KEY (id);


--
-- Name: roles roles_tenant_id_name_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.roles
    ADD CONSTRAINT roles_tenant_id_name_key UNIQUE (tenant_id, name);


--
-- Name: salary_components salary_components_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.salary_components
    ADD CONSTRAINT salary_components_pkey PRIMARY KEY (id);


--
-- Name: salary_structures salary_structures_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.salary_structures
    ADD CONSTRAINT salary_structures_pkey PRIMARY KEY (id);


--
-- Name: shedlock shedlock_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shedlock
    ADD CONSTRAINT shedlock_pkey PRIMARY KEY (name);


--
-- Name: shift_assignment_history shift_assignment_history_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shift_assignment_history
    ADD CONSTRAINT shift_assignment_history_pkey PRIMARY KEY (id);


--
-- Name: shift_policies shift_policies_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shift_policies
    ADD CONSTRAINT shift_policies_pkey PRIMARY KEY (id);


--
-- Name: shift_policies shift_policies_tenant_id_name_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shift_policies
    ADD CONSTRAINT shift_policies_tenant_id_name_key UNIQUE (tenant_id, name);


--
-- Name: shift_rotation_slots shift_rotation_slots_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shift_rotation_slots
    ADD CONSTRAINT shift_rotation_slots_pkey PRIMARY KEY (id);


--
-- Name: shift_rotation_slots shift_rotation_slots_rotation_id_slot_index_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shift_rotation_slots
    ADD CONSTRAINT shift_rotation_slots_rotation_id_slot_index_key UNIQUE (rotation_id, slot_index);


--
-- Name: shift_rotations shift_rotations_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shift_rotations
    ADD CONSTRAINT shift_rotations_pkey PRIMARY KEY (id);


--
-- Name: shift_rotations shift_rotations_tenant_id_code_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shift_rotations
    ADD CONSTRAINT shift_rotations_tenant_id_code_key UNIQUE (tenant_id, code);


--
-- Name: shifts shifts_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shifts
    ADD CONSTRAINT shifts_pkey PRIMARY KEY (id);


--
-- Name: shifts shifts_tenant_id_code_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shifts
    ADD CONSTRAINT shifts_tenant_id_code_key UNIQUE (tenant_id, code);


--
-- Name: states states_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.states
    ADD CONSTRAINT states_pkey PRIMARY KEY (id);


--
-- Name: states states_tenant_id_code_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.states
    ADD CONSTRAINT states_tenant_id_code_key UNIQUE (tenant_id, code);


--
-- Name: tenant_configuration_history tenant_configuration_history_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.tenant_configuration_history
    ADD CONSTRAINT tenant_configuration_history_pkey PRIMARY KEY (id);


--
-- Name: tenants tenants_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.tenants
    ADD CONSTRAINT tenants_pkey PRIMARY KEY (id);


--
-- Name: tenants tenants_tenant_code_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.tenants
    ADD CONSTRAINT tenants_tenant_code_key UNIQUE (tenant_code);


--
-- Name: training_courses training_courses_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.training_courses
    ADD CONSTRAINT training_courses_pkey PRIMARY KEY (id);


--
-- Name: training_enrollments training_enrollments_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.training_enrollments
    ADD CONSTRAINT training_enrollments_pkey PRIMARY KEY (id);


--
-- Name: training_sessions training_sessions_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.training_sessions
    ADD CONSTRAINT training_sessions_pkey PRIMARY KEY (id);


--
-- Name: user_roles user_roles_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.user_roles
    ADD CONSTRAINT user_roles_pkey PRIMARY KEY (id);


--
-- Name: user_roles user_roles_user_id_role_id_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.user_roles
    ADD CONSTRAINT user_roles_user_id_role_id_key UNIQUE (user_id, role_id);


--
-- Name: users users_email_key; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.users
    ADD CONSTRAINT users_email_key UNIQUE (email);


--
-- Name: users users_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.users
    ADD CONSTRAINT users_pkey PRIMARY KEY (id);


--
-- Name: asset_categories ux_asset_categories_code; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.asset_categories
    ADD CONSTRAINT ux_asset_categories_code UNIQUE (tenant_id, code);


--
-- Name: assets ux_assets_tag; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.assets
    ADD CONSTRAINT ux_assets_tag UNIQUE (tenant_id, asset_tag);


--
-- Name: candidates ux_candidates_email; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.candidates
    ADD CONSTRAINT ux_candidates_email UNIQUE (tenant_id, email);


--
-- Name: company_settings ux_company_settings_tenant; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.company_settings
    ADD CONSTRAINT ux_company_settings_tenant UNIQUE (tenant_id);


--
-- Name: employee_salary_details ux_employee_salary_effective; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_salary_details
    ADD CONSTRAINT ux_employee_salary_effective UNIQUE (tenant_id, employee_id, effective_from);


--
-- Name: employees ux_employees_tenant_code; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employees
    ADD CONSTRAINT ux_employees_tenant_code UNIQUE (tenant_id, employee_code);


--
-- Name: expense_categories ux_expense_categories_code; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.expense_categories
    ADD CONSTRAINT ux_expense_categories_code UNIQUE (tenant_id, code);


--
-- Name: helpdesk_categories ux_helpdesk_categories_code; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.helpdesk_categories
    ADD CONSTRAINT ux_helpdesk_categories_code UNIQUE (tenant_id, code);


--
-- Name: helpdesk_tickets ux_helpdesk_tickets_number; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.helpdesk_tickets
    ADD CONSTRAINT ux_helpdesk_tickets_number UNIQUE (tenant_id, ticket_number);


--
-- Name: job_applications ux_job_applications_candidate; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.job_applications
    ADD CONSTRAINT ux_job_applications_candidate UNIQUE (tenant_id, job_opening_id, candidate_id);


--
-- Name: job_openings ux_job_openings_code; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.job_openings
    ADD CONSTRAINT ux_job_openings_code UNIQUE (tenant_id, code);


--
-- Name: payroll_runs ux_payroll_runs_period; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.payroll_runs
    ADD CONSTRAINT ux_payroll_runs_period UNIQUE (tenant_id, payroll_year, payroll_month);


--
-- Name: payroll_settings ux_payroll_settings_tenant; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.payroll_settings
    ADD CONSTRAINT ux_payroll_settings_tenant UNIQUE (tenant_id);


--
-- Name: payslips ux_payslip_run_employee; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.payslips
    ADD CONSTRAINT ux_payslip_run_employee UNIQUE (tenant_id, payroll_run_id, employee_id);


--
-- Name: performance_reviews ux_performance_reviews_cycle_employee; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.performance_reviews
    ADD CONSTRAINT ux_performance_reviews_cycle_employee UNIQUE (tenant_id, review_cycle_id, employee_id);


--
-- Name: salary_components ux_salary_components_code; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.salary_components
    ADD CONSTRAINT ux_salary_components_code UNIQUE (tenant_id, salary_structure_id, code);


--
-- Name: salary_structures ux_salary_structures_code; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.salary_structures
    ADD CONSTRAINT ux_salary_structures_code UNIQUE (tenant_id, code);


--
-- Name: training_courses ux_training_courses_code; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.training_courses
    ADD CONSTRAINT ux_training_courses_code UNIQUE (tenant_id, code);


--
-- Name: training_enrollments ux_training_enrollments_session_employee; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.training_enrollments
    ADD CONSTRAINT ux_training_enrollments_session_employee UNIQUE (tenant_id, training_session_id, employee_id);


--
-- Name: weekly_off_configurations weekly_off_configurations_pkey; Type: CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.weekly_off_configurations
    ADD CONSTRAINT weekly_off_configurations_pkey PRIMARY KEY (id);


--
-- Name: ix_announcement_targets_tenant_announcement; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_announcement_targets_tenant_announcement ON hrm.announcement_targets USING btree (tenant_id, announcement_id);


--
-- Name: ix_announcements_published_by_user_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_announcements_published_by_user_id ON hrm.announcements USING btree (tenant_id, published_by_user_id);


--
-- Name: ix_announcements_tenant_published; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_announcements_tenant_published ON hrm.announcements USING btree (tenant_id, is_published, published_at_utc);


--
-- Name: ix_application_stage_changes; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_application_stage_changes ON hrm.application_stage_changes USING btree (tenant_id, job_application_id, changed_at_utc);


--
-- Name: ix_application_stage_changes_changed_by_user_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_application_stage_changes_changed_by_user_id ON hrm.application_stage_changes USING btree (tenant_id, changed_by_user_id);


--
-- Name: ix_asset_assignments_asset; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_asset_assignments_asset ON hrm.asset_assignments USING btree (tenant_id, asset_id, assigned_on);


--
-- Name: ix_asset_assignments_employee; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_asset_assignments_employee ON hrm.asset_assignments USING btree (tenant_id, employee_id, returned_on);


--
-- Name: ix_assets_asset_category_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_assets_asset_category_id ON hrm.assets USING btree (tenant_id, asset_category_id);


--
-- Name: ix_assets_branch_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_assets_branch_id ON hrm.assets USING btree (tenant_id, branch_id);


--
-- Name: ix_assets_status; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_assets_status ON hrm.assets USING btree (tenant_id, status);


--
-- Name: ix_assistant_exchanges_user; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_assistant_exchanges_user ON hrm.assistant_exchanges USING btree (tenant_id, user_id, asked_at_utc);


--
-- Name: ix_attendance_adjustments_adjusted_by_user_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_attendance_adjustments_adjusted_by_user_id ON hrm.attendance_adjustments USING btree (tenant_id, adjusted_by_user_id);


--
-- Name: ix_attendance_adjustments_record; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_attendance_adjustments_record ON hrm.attendance_adjustments USING btree (tenant_id, attendance_record_id, approved_at_utc);


--
-- Name: ix_attendance_adjustments_regularization_request_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_attendance_adjustments_regularization_request_id ON hrm.attendance_adjustments USING btree (tenant_id, regularization_request_id);


--
-- Name: ix_attendance_details_attendance_record_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_attendance_details_attendance_record_id ON hrm.attendance_details USING btree (tenant_id, attendance_record_id);


--
-- Name: ix_attendance_details_record_seq; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_attendance_details_record_seq ON hrm.attendance_details USING btree (attendance_record_id, sequence_order);


--
-- Name: ix_attendance_records_shift_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_attendance_records_shift_id ON hrm.attendance_records USING btree (tenant_id, shift_id);


--
-- Name: ix_attendance_regularization_requests_attendance_record_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_attendance_regularization_requests_attendance_record_id ON hrm.attendance_regularization_requests USING btree (tenant_id, attendance_record_id);


--
-- Name: ix_attendance_regularization_requests_hr_reviewer_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_attendance_regularization_requests_hr_reviewer_id ON hrm.attendance_regularization_requests USING btree (tenant_id, hr_reviewer_id);


--
-- Name: ix_attendance_regularization_requests_manager_reviewer_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_attendance_regularization_requests_manager_reviewer_id ON hrm.attendance_regularization_requests USING btree (tenant_id, manager_reviewer_id);


--
-- Name: ix_attendance_tenant_date_status; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_attendance_tenant_date_status ON hrm.attendance_records USING btree (tenant_id, attendance_date, status);


--
-- Name: ix_audit_logs_entity_time; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_audit_logs_entity_time ON hrm.audit_logs USING btree (entity_name, timestamp_utc);


--
-- Name: ix_audit_logs_tenant_entity_time; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_audit_logs_tenant_entity_time ON hrm.audit_logs USING btree (tenant_id, entity_name, timestamp_utc);


--
-- Name: ix_audit_logs_tenant_time; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_audit_logs_tenant_time ON hrm.audit_logs USING btree (tenant_id, timestamp_utc);


--
-- Name: ix_audit_logs_time; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_audit_logs_time ON hrm.audit_logs USING btree (timestamp_utc);


--
-- Name: ix_bio_sync_logs_started_status; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_bio_sync_logs_started_status ON hrm.biometric_sync_logs USING btree (started_at_utc, status);


--
-- Name: ix_bio_sync_logs_tenant_started; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_bio_sync_logs_tenant_started ON hrm.biometric_sync_logs USING btree (tenant_id, started_at_utc);


--
-- Name: ix_biometric_machines_api_configuration_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_biometric_machines_api_configuration_id ON hrm.biometric_machines USING btree (tenant_id, api_configuration_id);


--
-- Name: ix_biometric_machines_branch_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_biometric_machines_branch_id ON hrm.biometric_machines USING btree (tenant_id, branch_id);


--
-- Name: ix_biometric_sync_logs_api_configuration_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_biometric_sync_logs_api_configuration_id ON hrm.biometric_sync_logs USING btree (tenant_id, api_configuration_id);


--
-- Name: ix_biometric_sync_logs_biometric_machine_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_biometric_sync_logs_biometric_machine_id ON hrm.biometric_sync_logs USING btree (tenant_id, biometric_machine_id);


--
-- Name: ix_biometric_sync_logs_parent_sync_log_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_biometric_sync_logs_parent_sync_log_id ON hrm.biometric_sync_logs USING btree (tenant_id, parent_sync_log_id);


--
-- Name: ix_branch_holiday_mappings_holiday_calendar_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_branch_holiday_mappings_holiday_calendar_id ON hrm.branch_holiday_mappings USING btree (tenant_id, holiday_calendar_id);


--
-- Name: ix_branch_shift_assignments_rotation_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_branch_shift_assignments_rotation_id ON hrm.branch_shift_assignments USING btree (tenant_id, rotation_id);


--
-- Name: ix_branch_shift_assignments_shift_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_branch_shift_assignments_shift_id ON hrm.branch_shift_assignments USING btree (tenant_id, shift_id);


--
-- Name: ix_branch_shift_assignments_shift_policy_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_branch_shift_assignments_shift_policy_id ON hrm.branch_shift_assignments USING btree (tenant_id, shift_policy_id);


--
-- Name: ix_branch_shift_tenant_branch_active; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_branch_shift_tenant_branch_active ON hrm.branch_shift_assignments USING btree (tenant_id, branch_id, is_active);


--
-- Name: ix_branch_shift_tenant_from; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_branch_shift_tenant_from ON hrm.branch_shift_assignments USING btree (tenant_id, effective_from);


--
-- Name: ix_branches_state_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_branches_state_id ON hrm.branches USING btree (tenant_id, state_id);


--
-- Name: ix_branches_tenant_name; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_branches_tenant_name ON hrm.branches USING btree (tenant_id, name);


--
-- Name: ix_candidates_name; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_candidates_name ON hrm.candidates USING btree (tenant_id, full_name);


--
-- Name: ix_company_default_shift_rotation_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_company_default_shift_rotation_id ON hrm.company_default_shift USING btree (tenant_id, rotation_id);


--
-- Name: ix_company_default_shift_shift_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_company_default_shift_shift_id ON hrm.company_default_shift USING btree (tenant_id, shift_id);


--
-- Name: ix_company_default_shift_shift_policy_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_company_default_shift_shift_policy_id ON hrm.company_default_shift USING btree (tenant_id, shift_policy_id);


--
-- Name: ix_company_events_branch_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_company_events_branch_id ON hrm.company_events USING btree (tenant_id, branch_id);


--
-- Name: ix_company_events_tenant_date; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_company_events_tenant_date ON hrm.company_events USING btree (tenant_id, event_date);


--
-- Name: ix_company_shift_tenant_active; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_company_shift_tenant_active ON hrm.company_default_shift USING btree (tenant_id, is_active);


--
-- Name: ix_department_shift_assignments_rotation_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_department_shift_assignments_rotation_id ON hrm.department_shift_assignments USING btree (tenant_id, rotation_id);


--
-- Name: ix_department_shift_assignments_shift_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_department_shift_assignments_shift_id ON hrm.department_shift_assignments USING btree (tenant_id, shift_id);


--
-- Name: ix_department_shift_assignments_shift_policy_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_department_shift_assignments_shift_policy_id ON hrm.department_shift_assignments USING btree (tenant_id, shift_policy_id);


--
-- Name: ix_departments_head_employee_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_departments_head_employee_id ON hrm.departments USING btree (tenant_id, head_employee_id);


--
-- Name: ix_departments_parent_department_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_departments_parent_department_id ON hrm.departments USING btree (tenant_id, parent_department_id);


--
-- Name: ix_departments_tenant_name; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_departments_tenant_name ON hrm.departments USING btree (tenant_id, name);


--
-- Name: ix_dept_shift_tenant_dept_active; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_dept_shift_tenant_dept_active ON hrm.department_shift_assignments USING btree (tenant_id, department_id, is_active);


--
-- Name: ix_dept_shift_tenant_from; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_dept_shift_tenant_from ON hrm.department_shift_assignments USING btree (tenant_id, effective_from);


--
-- Name: ix_designations_tenant_level_title; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_designations_tenant_level_title ON hrm.designations USING btree (tenant_id, grade_level, title);


--
-- Name: ix_emp_documents_tenant_employee_uploaded; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_emp_documents_tenant_employee_uploaded ON hrm.employee_documents USING btree (tenant_id, employee_id, uploaded_at_utc);


--
-- Name: ix_emp_documents_tenant_group; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_emp_documents_tenant_group ON hrm.employee_documents USING btree (tenant_id, document_group_id);


--
-- Name: ix_emp_employment_tenant_exit; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_emp_employment_tenant_exit ON hrm.employee_employment_details USING btree (tenant_id, exit_date);


--
-- Name: ix_emp_employment_tenant_joining; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_emp_employment_tenant_joining ON hrm.employee_employment_details USING btree (tenant_id, joining_date);


--
-- Name: ix_emp_employment_tenant_status; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_emp_employment_tenant_status ON hrm.employee_employment_details USING btree (tenant_id, employment_status);


--
-- Name: ix_emp_personal_tenant_employee; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_emp_personal_tenant_employee ON hrm.employee_personal_details USING btree (tenant_id, employee_id);


--
-- Name: ix_emp_reporting_history_tenant_employee; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_emp_reporting_history_tenant_employee ON hrm.employee_reporting_history USING btree (tenant_id, employee_id, effective_from);


--
-- Name: ix_emp_shift_tenant_emp_active; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_emp_shift_tenant_emp_active ON hrm.employee_shift_assignments USING btree (tenant_id, employee_id, is_active);


--
-- Name: ix_emp_shift_tenant_from; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_emp_shift_tenant_from ON hrm.employee_shift_assignments USING btree (tenant_id, effective_from);


--
-- Name: ix_emp_status_history_tenant_employee; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_emp_status_history_tenant_employee ON hrm.employee_status_history USING btree (tenant_id, employee_id, effective_from);


--
-- Name: ix_employee_documents_uploaded_by_user_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_employee_documents_uploaded_by_user_id ON hrm.employee_documents USING btree (tenant_id, uploaded_by_user_id);


--
-- Name: ix_employee_employment_details_employee_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_employee_employment_details_employee_id ON hrm.employee_employment_details USING btree (tenant_id, employee_id);


--
-- Name: ix_employee_holiday_assignments_holiday_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_employee_holiday_assignments_holiday_id ON hrm.employee_holiday_assignments USING btree (tenant_id, holiday_id);


--
-- Name: ix_employee_leave_balances_leave_type_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_employee_leave_balances_leave_type_id ON hrm.employee_leave_balances USING btree (tenant_id, leave_type_id);


--
-- Name: ix_employee_reporting_history_new_manager_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_employee_reporting_history_new_manager_id ON hrm.employee_reporting_history USING btree (tenant_id, new_manager_id);


--
-- Name: ix_employee_reporting_history_previous_manager_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_employee_reporting_history_previous_manager_id ON hrm.employee_reporting_history USING btree (tenant_id, previous_manager_id);


--
-- Name: ix_employee_salary_details_salary_structure_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_employee_salary_details_salary_structure_id ON hrm.employee_salary_details USING btree (tenant_id, salary_structure_id);


--
-- Name: ix_employee_salary_employee; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_employee_salary_employee ON hrm.employee_salary_details USING btree (tenant_id, employee_id, effective_from);


--
-- Name: ix_employee_shift_assignments_rotation_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_employee_shift_assignments_rotation_id ON hrm.employee_shift_assignments USING btree (tenant_id, rotation_id);


--
-- Name: ix_employee_shift_assignments_shift_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_employee_shift_assignments_shift_id ON hrm.employee_shift_assignments USING btree (tenant_id, shift_id);


--
-- Name: ix_employee_shift_assignments_shift_policy_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_employee_shift_assignments_shift_policy_id ON hrm.employee_shift_assignments USING btree (tenant_id, shift_policy_id);


--
-- Name: ix_employee_status_history_new_branch_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_employee_status_history_new_branch_id ON hrm.employee_status_history USING btree (tenant_id, new_branch_id);


--
-- Name: ix_employee_status_history_new_department_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_employee_status_history_new_department_id ON hrm.employee_status_history USING btree (tenant_id, new_department_id);


--
-- Name: ix_employee_status_history_previous_branch_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_employee_status_history_previous_branch_id ON hrm.employee_status_history USING btree (tenant_id, previous_branch_id);


--
-- Name: ix_employee_status_history_previous_department_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_employee_status_history_previous_department_id ON hrm.employee_status_history USING btree (tenant_id, previous_department_id);


--
-- Name: ix_employees_tenant_biometric; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_employees_tenant_biometric ON hrm.employees USING btree (tenant_id, biometric_employee_code);


--
-- Name: ix_employees_tenant_branch; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_employees_tenant_branch ON hrm.employees USING btree (tenant_id, branch_id);


--
-- Name: ix_employees_tenant_code_pattern; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_employees_tenant_code_pattern ON hrm.employees USING btree (tenant_id, lower((employee_code)::text) varchar_pattern_ops);


--
-- Name: ix_employees_tenant_department; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_employees_tenant_department ON hrm.employees USING btree (tenant_id, department_id);


--
-- Name: ix_employees_tenant_designation; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_employees_tenant_designation ON hrm.employees USING btree (tenant_id, designation_id);


--
-- Name: ix_employees_tenant_email; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_employees_tenant_email ON hrm.employees USING btree (tenant_id, work_email);


--
-- Name: ix_employees_tenant_email_pattern; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_employees_tenant_email_pattern ON hrm.employees USING btree (tenant_id, lower((work_email)::text) varchar_pattern_ops);


--
-- Name: ix_employees_tenant_manager; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_employees_tenant_manager ON hrm.employees USING btree (tenant_id, reporting_manager_id);


--
-- Name: ix_employees_tenant_name; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_employees_tenant_name ON hrm.employees USING btree (tenant_id, full_name);


--
-- Name: ix_employees_tenant_name_pattern; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_employees_tenant_name_pattern ON hrm.employees USING btree (tenant_id, lower((full_name)::text) varchar_pattern_ops);


--
-- Name: ix_expense_claims_employee; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_expense_claims_employee ON hrm.expense_claims USING btree (tenant_id, employee_id, status);


--
-- Name: ix_expense_claims_finance_decided_by_user_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_expense_claims_finance_decided_by_user_id ON hrm.expense_claims USING btree (tenant_id, finance_decided_by_user_id);


--
-- Name: ix_expense_claims_manager_decided_by_user_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_expense_claims_manager_decided_by_user_id ON hrm.expense_claims USING btree (tenant_id, manager_decided_by_user_id);


--
-- Name: ix_expense_claims_status; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_expense_claims_status ON hrm.expense_claims USING btree (tenant_id, status);


--
-- Name: ix_expense_items_claim; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_expense_items_claim ON hrm.expense_items USING btree (tenant_id, expense_claim_id);


--
-- Name: ix_expense_items_expense_category_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_expense_items_expense_category_id ON hrm.expense_items USING btree (tenant_id, expense_category_id);


--
-- Name: ix_goals_employee_cycle; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_goals_employee_cycle ON hrm.goals USING btree (tenant_id, employee_id, review_cycle_id);


--
-- Name: ix_goals_review_cycle_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_goals_review_cycle_id ON hrm.goals USING btree (tenant_id, review_cycle_id);


--
-- Name: ix_headcount_plans_branch_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_headcount_plans_branch_id ON hrm.headcount_plans USING btree (tenant_id, branch_id);


--
-- Name: ix_headcount_plans_department_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_headcount_plans_department_id ON hrm.headcount_plans USING btree (tenant_id, department_id);


--
-- Name: ix_headcount_plans_designation_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_headcount_plans_designation_id ON hrm.headcount_plans USING btree (tenant_id, designation_id);


--
-- Name: ix_headcount_plans_year; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_headcount_plans_year ON hrm.headcount_plans USING btree (tenant_id, plan_year, department_id);


--
-- Name: ix_helpdesk_comments_author_user_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_helpdesk_comments_author_user_id ON hrm.helpdesk_comments USING btree (tenant_id, author_user_id);


--
-- Name: ix_helpdesk_comments_ticket; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_helpdesk_comments_ticket ON hrm.helpdesk_comments USING btree (tenant_id, helpdesk_ticket_id, posted_at_utc);


--
-- Name: ix_helpdesk_tickets_assignee_user_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_helpdesk_tickets_assignee_user_id ON hrm.helpdesk_tickets USING btree (tenant_id, assignee_user_id);


--
-- Name: ix_helpdesk_tickets_helpdesk_category_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_helpdesk_tickets_helpdesk_category_id ON hrm.helpdesk_tickets USING btree (tenant_id, helpdesk_category_id);


--
-- Name: ix_helpdesk_tickets_requester; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_helpdesk_tickets_requester ON hrm.helpdesk_tickets USING btree (tenant_id, requester_employee_id);


--
-- Name: ix_helpdesk_tickets_status; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_helpdesk_tickets_status ON hrm.helpdesk_tickets USING btree (tenant_id, status, due_at_utc);


--
-- Name: ix_holiday_calendars_state_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_holiday_calendars_state_id ON hrm.holiday_calendars USING btree (tenant_id, state_id);


--
-- Name: ix_holiday_calendars_tenant_year_active; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_holiday_calendars_tenant_year_active ON hrm.holiday_calendars USING btree (tenant_id, calendar_year, is_active);


--
-- Name: ix_holidays_tenant_calendar_date; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_holidays_tenant_calendar_date ON hrm.holidays USING btree (tenant_id, holiday_calendar_id, holiday_date);


--
-- Name: ix_interviews_application; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_interviews_application ON hrm.interviews USING btree (tenant_id, job_application_id);


--
-- Name: ix_interviews_interviewer; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_interviews_interviewer ON hrm.interviews USING btree (tenant_id, interviewer_employee_id, scheduled_at_utc);


--
-- Name: ix_job_applications_candidate_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_job_applications_candidate_id ON hrm.job_applications USING btree (tenant_id, candidate_id);


--
-- Name: ix_job_applications_hired_employee_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_job_applications_hired_employee_id ON hrm.job_applications USING btree (tenant_id, hired_employee_id);


--
-- Name: ix_job_applications_opening_stage; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_job_applications_opening_stage ON hrm.job_applications USING btree (tenant_id, job_opening_id, stage);


--
-- Name: ix_job_openings_branch_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_job_openings_branch_id ON hrm.job_openings USING btree (tenant_id, branch_id);


--
-- Name: ix_job_openings_department_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_job_openings_department_id ON hrm.job_openings USING btree (tenant_id, department_id);


--
-- Name: ix_job_openings_designation_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_job_openings_designation_id ON hrm.job_openings USING btree (tenant_id, designation_id);


--
-- Name: ix_job_openings_hiring_manager_employee_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_job_openings_hiring_manager_employee_id ON hrm.job_openings USING btree (tenant_id, hiring_manager_employee_id);


--
-- Name: ix_job_openings_status; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_job_openings_status ON hrm.job_openings USING btree (tenant_id, status);


--
-- Name: ix_knowledge_articles_published; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_knowledge_articles_published ON hrm.knowledge_articles USING btree (tenant_id, is_published);


--
-- Name: ix_leave_applications_leave_type_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_leave_applications_leave_type_id ON hrm.leave_applications USING btree (tenant_id, leave_type_id);


--
-- Name: ix_leave_approvals_application; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_leave_approvals_application ON hrm.leave_approvals USING btree (leave_application_id, decided_at_utc);


--
-- Name: ix_leave_approvals_approver_user_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_leave_approvals_approver_user_id ON hrm.leave_approvals USING btree (tenant_id, approver_user_id);


--
-- Name: ix_leave_approvals_leave_application_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_leave_approvals_leave_application_id ON hrm.leave_approvals USING btree (tenant_id, leave_application_id);


--
-- Name: ix_leave_apps_tenant_applied; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_leave_apps_tenant_applied ON hrm.leave_applications USING btree (tenant_id, applied_at_utc);


--
-- Name: ix_leave_apps_tenant_dates; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_leave_apps_tenant_dates ON hrm.leave_applications USING btree (tenant_id, from_date, to_date);


--
-- Name: ix_leave_apps_tenant_emp_status_dates; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_leave_apps_tenant_emp_status_dates ON hrm.leave_applications USING btree (tenant_id, employee_id, status, from_date, to_date);


--
-- Name: ix_leave_apps_tenant_status; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_leave_apps_tenant_status ON hrm.leave_applications USING btree (tenant_id, status);


--
-- Name: ix_leave_balances_tenant_year; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_leave_balances_tenant_year ON hrm.employee_leave_balances USING btree (tenant_id, leave_year);


--
-- Name: ix_leave_policies_tenant_type; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_leave_policies_tenant_type ON hrm.leave_policies USING btree (tenant_id, leave_type_id);


--
-- Name: ix_leave_transactions_leave_application_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_leave_transactions_leave_application_id ON hrm.leave_transactions USING btree (tenant_id, leave_application_id);


--
-- Name: ix_leave_transactions_leave_type_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_leave_transactions_leave_type_id ON hrm.leave_transactions USING btree (tenant_id, leave_type_id);


--
-- Name: ix_leave_tx_tenant_created; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_leave_tx_tenant_created ON hrm.leave_transactions USING btree (tenant_id, created_at_utc);


--
-- Name: ix_leave_tx_tenant_emp_created; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_leave_tx_tenant_emp_created ON hrm.leave_transactions USING btree (tenant_id, employee_id, created_at_utc);


--
-- Name: ix_leave_tx_tenant_emp_type_period; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_leave_tx_tenant_emp_type_period ON hrm.leave_transactions USING btree (tenant_id, employee_id, leave_type_id, accrual_period);


--
-- Name: ix_notification_recipients_notification_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_notification_recipients_notification_id ON hrm.notification_recipients USING btree (tenant_id, notification_id);


--
-- Name: ix_notification_recipients_tenant_email; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_notification_recipients_tenant_email ON hrm.notification_recipients USING btree (tenant_id, email_status);


--
-- Name: ix_notification_recipients_tenant_user_created; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_notification_recipients_tenant_user_created ON hrm.notification_recipients USING btree (tenant_id, user_id, in_app, created_at_utc);


--
-- Name: ix_notifications_tenant_created; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_notifications_tenant_created ON hrm.notifications USING btree (tenant_id, created_at_utc);


--
-- Name: ix_org_hierarchy_tenant_branch_dept; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_org_hierarchy_tenant_branch_dept ON hrm.organization_hierarchy USING btree (tenant_id, branch_id, department_id);


--
-- Name: ix_organization_hierarchy_department_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_organization_hierarchy_department_id ON hrm.organization_hierarchy USING btree (tenant_id, department_id);


--
-- Name: ix_organization_hierarchy_manager_employee_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_organization_hierarchy_manager_employee_id ON hrm.organization_hierarchy USING btree (tenant_id, manager_employee_id);


--
-- Name: ix_organization_hierarchy_parent_node_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_organization_hierarchy_parent_node_id ON hrm.organization_hierarchy USING btree (tenant_id, parent_node_id);


--
-- Name: ix_payroll_runs_approved_by_user_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_payroll_runs_approved_by_user_id ON hrm.payroll_runs USING btree (tenant_id, approved_by_user_id);


--
-- Name: ix_payslip_lines_payslip; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_payslip_lines_payslip ON hrm.payslip_lines USING btree (tenant_id, payslip_id, sort_order);


--
-- Name: ix_payslips_employee; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_payslips_employee ON hrm.payslips USING btree (tenant_id, employee_id);


--
-- Name: ix_payslips_payroll_run_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_payslips_payroll_run_id ON hrm.payslips USING btree (tenant_id, payroll_run_id);


--
-- Name: ix_performance_reviews_employee_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_performance_reviews_employee_id ON hrm.performance_reviews USING btree (tenant_id, employee_id);


--
-- Name: ix_performance_reviews_review_cycle_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_performance_reviews_review_cycle_id ON hrm.performance_reviews USING btree (tenant_id, review_cycle_id);


--
-- Name: ix_performance_reviews_reviewer; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_performance_reviews_reviewer ON hrm.performance_reviews USING btree (tenant_id, reviewer_employee_id, status);


--
-- Name: ix_raw_punch_logs_batch_sync_log_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_raw_punch_logs_batch_sync_log_id ON hrm.raw_punch_logs USING btree (tenant_id, batch_sync_log_id);


--
-- Name: ix_raw_punch_logs_biometric_machine_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_raw_punch_logs_biometric_machine_id ON hrm.raw_punch_logs USING btree (tenant_id, biometric_machine_id);


--
-- Name: ix_raw_punches_tenant_emp_time; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_raw_punches_tenant_emp_time ON hrm.raw_punch_logs USING btree (tenant_id, employee_id, punch_timestamp_utc);


--
-- Name: ix_raw_punches_tenant_time; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_raw_punches_tenant_time ON hrm.raw_punch_logs USING btree (tenant_id, punch_timestamp_utc);


--
-- Name: ix_refresh_tokens_user_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_refresh_tokens_user_id ON hrm.refresh_tokens USING btree (tenant_id, user_id);


--
-- Name: ix_refresh_tokens_user_revoked; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_refresh_tokens_user_revoked ON hrm.refresh_tokens USING btree (user_id, revoked_at_utc);


--
-- Name: ix_regularizations_tenant_created; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_regularizations_tenant_created ON hrm.attendance_regularization_requests USING btree (tenant_id, created_at_utc);


--
-- Name: ix_regularizations_tenant_emp_created; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_regularizations_tenant_emp_created ON hrm.attendance_regularization_requests USING btree (tenant_id, employee_id, created_at_utc);


--
-- Name: ix_regularizations_tenant_status; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_regularizations_tenant_status ON hrm.attendance_regularization_requests USING btree (tenant_id, status);


--
-- Name: ix_review_cycles_period; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_review_cycles_period ON hrm.review_cycles USING btree (tenant_id, period_start);


--
-- Name: ix_role_permissions_permission_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_role_permissions_permission_id ON hrm.role_permissions USING btree (permission_id);


--
-- Name: ix_rotation_slots_tenant_rotation; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_rotation_slots_tenant_rotation ON hrm.shift_rotation_slots USING btree (tenant_id, rotation_id);


--
-- Name: ix_salary_components_structure; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_salary_components_structure ON hrm.salary_components USING btree (tenant_id, salary_structure_id, sort_order);


--
-- Name: ix_shift_assignment_history_employee_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_shift_assignment_history_employee_id ON hrm.shift_assignment_history USING btree (tenant_id, employee_id);


--
-- Name: ix_shift_assignment_history_rotation_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_shift_assignment_history_rotation_id ON hrm.shift_assignment_history USING btree (tenant_id, rotation_id);


--
-- Name: ix_shift_assignment_history_shift_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_shift_assignment_history_shift_id ON hrm.shift_assignment_history USING btree (tenant_id, shift_id);


--
-- Name: ix_shift_history_tenant_created; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_shift_history_tenant_created ON hrm.shift_assignment_history USING btree (tenant_id, created_at_utc);


--
-- Name: ix_shift_rotation_slots_shift_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_shift_rotation_slots_shift_id ON hrm.shift_rotation_slots USING btree (tenant_id, shift_id);


--
-- Name: ix_shifts_tenant_start; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_shifts_tenant_start ON hrm.shifts USING btree (tenant_id, start_time);


--
-- Name: ix_states_tenant_name; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_states_tenant_name ON hrm.states USING btree (tenant_id, name);


--
-- Name: ix_tenant_config_history_tenant_created; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_tenant_config_history_tenant_created ON hrm.tenant_configuration_history USING btree (tenant_id, created_at_utc);


--
-- Name: ix_training_enrollments_employee; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_training_enrollments_employee ON hrm.training_enrollments USING btree (tenant_id, employee_id);


--
-- Name: ix_training_enrollments_training_session_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_training_enrollments_training_session_id ON hrm.training_enrollments USING btree (tenant_id, training_session_id);


--
-- Name: ix_training_sessions_start; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_training_sessions_start ON hrm.training_sessions USING btree (tenant_id, starts_at_utc);


--
-- Name: ix_training_sessions_training_course_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_training_sessions_training_course_id ON hrm.training_sessions USING btree (tenant_id, training_course_id);


--
-- Name: ix_user_roles_role_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_user_roles_role_id ON hrm.user_roles USING btree (tenant_id, role_id);


--
-- Name: ix_user_roles_user_id; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_user_roles_user_id ON hrm.user_roles USING btree (tenant_id, user_id);


--
-- Name: ix_users_tenant_employee; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_users_tenant_employee ON hrm.users USING btree (tenant_id, employee_id);


--
-- Name: ix_users_tenant_name; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_users_tenant_name ON hrm.users USING btree (tenant_id, full_name);


--
-- Name: ix_weekly_off_tenant_scope; Type: INDEX; Schema: hrm; Owner: -
--

CREATE INDEX ix_weekly_off_tenant_scope ON hrm.weekly_off_configurations USING btree (tenant_id, scope_level, scope_entity_id);


--
-- Name: ux_platform_settings_singleton; Type: INDEX; Schema: hrm; Owner: -
--

CREATE UNIQUE INDEX ux_platform_settings_singleton ON hrm.platform_settings USING btree ((true));


--
-- Name: ux_roles_global_name; Type: INDEX; Schema: hrm; Owner: -
--

CREATE UNIQUE INDEX ux_roles_global_name ON hrm.roles USING btree (name) WHERE (tenant_id IS NULL);


--
-- Name: announcement_targets fk_announcement_targets_announcement_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.announcement_targets
    ADD CONSTRAINT fk_announcement_targets_announcement_id FOREIGN KEY (announcement_id) REFERENCES hrm.announcements(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: announcement_targets fk_announcement_targets_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.announcement_targets
    ADD CONSTRAINT fk_announcement_targets_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: announcement_targets fk_announcement_targets_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.announcement_targets
    ADD CONSTRAINT fk_announcement_targets_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: announcement_targets fk_announcement_targets_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.announcement_targets
    ADD CONSTRAINT fk_announcement_targets_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: announcements fk_announcements_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.announcements
    ADD CONSTRAINT fk_announcements_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: announcements fk_announcements_published_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.announcements
    ADD CONSTRAINT fk_announcements_published_by_user_id FOREIGN KEY (published_by_user_id) REFERENCES hrm.users(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: announcements fk_announcements_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.announcements
    ADD CONSTRAINT fk_announcements_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: announcements fk_announcements_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.announcements
    ADD CONSTRAINT fk_announcements_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: application_stage_changes fk_application_stage_changes_changed_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.application_stage_changes
    ADD CONSTRAINT fk_application_stage_changes_changed_by_user_id FOREIGN KEY (changed_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: application_stage_changes fk_application_stage_changes_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.application_stage_changes
    ADD CONSTRAINT fk_application_stage_changes_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: application_stage_changes fk_application_stage_changes_job_application_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.application_stage_changes
    ADD CONSTRAINT fk_application_stage_changes_job_application_id FOREIGN KEY (job_application_id) REFERENCES hrm.job_applications(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: application_stage_changes fk_application_stage_changes_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.application_stage_changes
    ADD CONSTRAINT fk_application_stage_changes_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: application_stage_changes fk_application_stage_changes_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.application_stage_changes
    ADD CONSTRAINT fk_application_stage_changes_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: asset_assignments fk_asset_assignments_asset_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.asset_assignments
    ADD CONSTRAINT fk_asset_assignments_asset_id FOREIGN KEY (asset_id) REFERENCES hrm.assets(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: asset_assignments fk_asset_assignments_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.asset_assignments
    ADD CONSTRAINT fk_asset_assignments_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: asset_assignments fk_asset_assignments_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.asset_assignments
    ADD CONSTRAINT fk_asset_assignments_employee_id FOREIGN KEY (employee_id) REFERENCES hrm.employees(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: asset_assignments fk_asset_assignments_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.asset_assignments
    ADD CONSTRAINT fk_asset_assignments_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: asset_assignments fk_asset_assignments_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.asset_assignments
    ADD CONSTRAINT fk_asset_assignments_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: asset_categories fk_asset_categories_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.asset_categories
    ADD CONSTRAINT fk_asset_categories_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: asset_categories fk_asset_categories_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.asset_categories
    ADD CONSTRAINT fk_asset_categories_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: asset_categories fk_asset_categories_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.asset_categories
    ADD CONSTRAINT fk_asset_categories_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: assets fk_assets_asset_category_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.assets
    ADD CONSTRAINT fk_assets_asset_category_id FOREIGN KEY (asset_category_id) REFERENCES hrm.asset_categories(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: assets fk_assets_branch_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.assets
    ADD CONSTRAINT fk_assets_branch_id FOREIGN KEY (branch_id) REFERENCES hrm.branches(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: assets fk_assets_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.assets
    ADD CONSTRAINT fk_assets_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: assets fk_assets_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.assets
    ADD CONSTRAINT fk_assets_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: assets fk_assets_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.assets
    ADD CONSTRAINT fk_assets_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: assistant_exchanges fk_assistant_exchanges_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.assistant_exchanges
    ADD CONSTRAINT fk_assistant_exchanges_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: assistant_exchanges fk_assistant_exchanges_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.assistant_exchanges
    ADD CONSTRAINT fk_assistant_exchanges_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: assistant_exchanges fk_assistant_exchanges_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.assistant_exchanges
    ADD CONSTRAINT fk_assistant_exchanges_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: assistant_exchanges fk_assistant_exchanges_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.assistant_exchanges
    ADD CONSTRAINT fk_assistant_exchanges_user_id FOREIGN KEY (user_id) REFERENCES hrm.users(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: attendance_adjustments fk_attendance_adjustments_adjusted_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_adjustments
    ADD CONSTRAINT fk_attendance_adjustments_adjusted_by_user_id FOREIGN KEY (adjusted_by_user_id) REFERENCES hrm.users(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: attendance_adjustments fk_attendance_adjustments_attendance_record_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_adjustments
    ADD CONSTRAINT fk_attendance_adjustments_attendance_record_id FOREIGN KEY (attendance_record_id) REFERENCES hrm.attendance_records(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: attendance_adjustments fk_attendance_adjustments_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_adjustments
    ADD CONSTRAINT fk_attendance_adjustments_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: attendance_adjustments fk_attendance_adjustments_regularization_request_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_adjustments
    ADD CONSTRAINT fk_attendance_adjustments_regularization_request_id FOREIGN KEY (regularization_request_id) REFERENCES hrm.attendance_regularization_requests(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: attendance_adjustments fk_attendance_adjustments_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_adjustments
    ADD CONSTRAINT fk_attendance_adjustments_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: attendance_adjustments fk_attendance_adjustments_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_adjustments
    ADD CONSTRAINT fk_attendance_adjustments_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: attendance_details fk_attendance_details_attendance_record_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_details
    ADD CONSTRAINT fk_attendance_details_attendance_record_id FOREIGN KEY (attendance_record_id) REFERENCES hrm.attendance_records(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: attendance_details fk_attendance_details_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_details
    ADD CONSTRAINT fk_attendance_details_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: attendance_details fk_attendance_details_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_details
    ADD CONSTRAINT fk_attendance_details_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: attendance_details fk_attendance_details_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_details
    ADD CONSTRAINT fk_attendance_details_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: attendance_records fk_attendance_records_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_records
    ADD CONSTRAINT fk_attendance_records_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: attendance_records fk_attendance_records_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_records
    ADD CONSTRAINT fk_attendance_records_employee_id FOREIGN KEY (employee_id) REFERENCES hrm.employees(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: attendance_records fk_attendance_records_shift_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_records
    ADD CONSTRAINT fk_attendance_records_shift_id FOREIGN KEY (shift_id) REFERENCES hrm.shifts(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: attendance_records fk_attendance_records_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_records
    ADD CONSTRAINT fk_attendance_records_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: attendance_records fk_attendance_records_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_records
    ADD CONSTRAINT fk_attendance_records_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: attendance_regularization_requests fk_attendance_regularization_requests_attendance_record_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_regularization_requests
    ADD CONSTRAINT fk_attendance_regularization_requests_attendance_record_id FOREIGN KEY (attendance_record_id) REFERENCES hrm.attendance_records(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: attendance_regularization_requests fk_attendance_regularization_requests_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_regularization_requests
    ADD CONSTRAINT fk_attendance_regularization_requests_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: attendance_regularization_requests fk_attendance_regularization_requests_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_regularization_requests
    ADD CONSTRAINT fk_attendance_regularization_requests_employee_id FOREIGN KEY (employee_id) REFERENCES hrm.employees(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: attendance_regularization_requests fk_attendance_regularization_requests_hr_reviewer_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_regularization_requests
    ADD CONSTRAINT fk_attendance_regularization_requests_hr_reviewer_id FOREIGN KEY (hr_reviewer_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: attendance_regularization_requests fk_attendance_regularization_requests_manager_reviewer_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_regularization_requests
    ADD CONSTRAINT fk_attendance_regularization_requests_manager_reviewer_id FOREIGN KEY (manager_reviewer_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: attendance_regularization_requests fk_attendance_regularization_requests_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_regularization_requests
    ADD CONSTRAINT fk_attendance_regularization_requests_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: attendance_regularization_requests fk_attendance_regularization_requests_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.attendance_regularization_requests
    ADD CONSTRAINT fk_attendance_regularization_requests_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: audit_logs fk_audit_logs_actor_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.audit_logs
    ADD CONSTRAINT fk_audit_logs_actor_user_id FOREIGN KEY (actor_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: audit_logs fk_audit_logs_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.audit_logs
    ADD CONSTRAINT fk_audit_logs_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: biometric_api_configurations fk_biometric_api_configurations_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.biometric_api_configurations
    ADD CONSTRAINT fk_biometric_api_configurations_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: biometric_api_configurations fk_biometric_api_configurations_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.biometric_api_configurations
    ADD CONSTRAINT fk_biometric_api_configurations_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: biometric_api_configurations fk_biometric_api_configurations_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.biometric_api_configurations
    ADD CONSTRAINT fk_biometric_api_configurations_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: biometric_machines fk_biometric_machines_api_configuration_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.biometric_machines
    ADD CONSTRAINT fk_biometric_machines_api_configuration_id FOREIGN KEY (api_configuration_id) REFERENCES hrm.biometric_api_configurations(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: biometric_machines fk_biometric_machines_branch_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.biometric_machines
    ADD CONSTRAINT fk_biometric_machines_branch_id FOREIGN KEY (branch_id) REFERENCES hrm.branches(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: biometric_machines fk_biometric_machines_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.biometric_machines
    ADD CONSTRAINT fk_biometric_machines_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: biometric_machines fk_biometric_machines_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.biometric_machines
    ADD CONSTRAINT fk_biometric_machines_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: biometric_machines fk_biometric_machines_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.biometric_machines
    ADD CONSTRAINT fk_biometric_machines_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: biometric_sync_logs fk_biometric_sync_logs_api_configuration_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.biometric_sync_logs
    ADD CONSTRAINT fk_biometric_sync_logs_api_configuration_id FOREIGN KEY (api_configuration_id) REFERENCES hrm.biometric_api_configurations(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: biometric_sync_logs fk_biometric_sync_logs_biometric_machine_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.biometric_sync_logs
    ADD CONSTRAINT fk_biometric_sync_logs_biometric_machine_id FOREIGN KEY (biometric_machine_id) REFERENCES hrm.biometric_machines(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: biometric_sync_logs fk_biometric_sync_logs_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.biometric_sync_logs
    ADD CONSTRAINT fk_biometric_sync_logs_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: biometric_sync_logs fk_biometric_sync_logs_parent_sync_log_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.biometric_sync_logs
    ADD CONSTRAINT fk_biometric_sync_logs_parent_sync_log_id FOREIGN KEY (parent_sync_log_id) REFERENCES hrm.biometric_sync_logs(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: biometric_sync_logs fk_biometric_sync_logs_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.biometric_sync_logs
    ADD CONSTRAINT fk_biometric_sync_logs_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: biometric_sync_logs fk_biometric_sync_logs_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.biometric_sync_logs
    ADD CONSTRAINT fk_biometric_sync_logs_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: branch_holiday_mappings fk_branch_holiday_mappings_branch_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.branch_holiday_mappings
    ADD CONSTRAINT fk_branch_holiday_mappings_branch_id FOREIGN KEY (branch_id) REFERENCES hrm.branches(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: branch_holiday_mappings fk_branch_holiday_mappings_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.branch_holiday_mappings
    ADD CONSTRAINT fk_branch_holiday_mappings_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: branch_holiday_mappings fk_branch_holiday_mappings_holiday_calendar_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.branch_holiday_mappings
    ADD CONSTRAINT fk_branch_holiday_mappings_holiday_calendar_id FOREIGN KEY (holiday_calendar_id) REFERENCES hrm.holiday_calendars(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: branch_holiday_mappings fk_branch_holiday_mappings_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.branch_holiday_mappings
    ADD CONSTRAINT fk_branch_holiday_mappings_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: branch_holiday_mappings fk_branch_holiday_mappings_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.branch_holiday_mappings
    ADD CONSTRAINT fk_branch_holiday_mappings_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: branch_shift_assignments fk_branch_shift_assignments_branch_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.branch_shift_assignments
    ADD CONSTRAINT fk_branch_shift_assignments_branch_id FOREIGN KEY (branch_id) REFERENCES hrm.branches(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: branch_shift_assignments fk_branch_shift_assignments_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.branch_shift_assignments
    ADD CONSTRAINT fk_branch_shift_assignments_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: branch_shift_assignments fk_branch_shift_assignments_rotation_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.branch_shift_assignments
    ADD CONSTRAINT fk_branch_shift_assignments_rotation_id FOREIGN KEY (rotation_id) REFERENCES hrm.shift_rotations(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: branch_shift_assignments fk_branch_shift_assignments_shift_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.branch_shift_assignments
    ADD CONSTRAINT fk_branch_shift_assignments_shift_id FOREIGN KEY (shift_id) REFERENCES hrm.shifts(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: branch_shift_assignments fk_branch_shift_assignments_shift_policy_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.branch_shift_assignments
    ADD CONSTRAINT fk_branch_shift_assignments_shift_policy_id FOREIGN KEY (shift_policy_id) REFERENCES hrm.shift_policies(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: branch_shift_assignments fk_branch_shift_assignments_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.branch_shift_assignments
    ADD CONSTRAINT fk_branch_shift_assignments_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: branch_shift_assignments fk_branch_shift_assignments_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.branch_shift_assignments
    ADD CONSTRAINT fk_branch_shift_assignments_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: branches fk_branches_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.branches
    ADD CONSTRAINT fk_branches_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: branches fk_branches_state_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.branches
    ADD CONSTRAINT fk_branches_state_id FOREIGN KEY (state_id) REFERENCES hrm.states(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: branches fk_branches_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.branches
    ADD CONSTRAINT fk_branches_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: branches fk_branches_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.branches
    ADD CONSTRAINT fk_branches_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: candidates fk_candidates_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.candidates
    ADD CONSTRAINT fk_candidates_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: candidates fk_candidates_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.candidates
    ADD CONSTRAINT fk_candidates_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: candidates fk_candidates_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.candidates
    ADD CONSTRAINT fk_candidates_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: company_default_shift fk_company_default_shift_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.company_default_shift
    ADD CONSTRAINT fk_company_default_shift_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: company_default_shift fk_company_default_shift_rotation_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.company_default_shift
    ADD CONSTRAINT fk_company_default_shift_rotation_id FOREIGN KEY (rotation_id) REFERENCES hrm.shift_rotations(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: company_default_shift fk_company_default_shift_shift_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.company_default_shift
    ADD CONSTRAINT fk_company_default_shift_shift_id FOREIGN KEY (shift_id) REFERENCES hrm.shifts(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: company_default_shift fk_company_default_shift_shift_policy_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.company_default_shift
    ADD CONSTRAINT fk_company_default_shift_shift_policy_id FOREIGN KEY (shift_policy_id) REFERENCES hrm.shift_policies(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: company_default_shift fk_company_default_shift_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.company_default_shift
    ADD CONSTRAINT fk_company_default_shift_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: company_default_shift fk_company_default_shift_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.company_default_shift
    ADD CONSTRAINT fk_company_default_shift_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: company_events fk_company_events_branch_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.company_events
    ADD CONSTRAINT fk_company_events_branch_id FOREIGN KEY (branch_id) REFERENCES hrm.branches(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: company_events fk_company_events_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.company_events
    ADD CONSTRAINT fk_company_events_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: company_events fk_company_events_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.company_events
    ADD CONSTRAINT fk_company_events_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: company_events fk_company_events_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.company_events
    ADD CONSTRAINT fk_company_events_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: company_settings fk_company_settings_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.company_settings
    ADD CONSTRAINT fk_company_settings_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: company_settings fk_company_settings_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.company_settings
    ADD CONSTRAINT fk_company_settings_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: company_settings fk_company_settings_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.company_settings
    ADD CONSTRAINT fk_company_settings_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: department_shift_assignments fk_department_shift_assignments_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.department_shift_assignments
    ADD CONSTRAINT fk_department_shift_assignments_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: department_shift_assignments fk_department_shift_assignments_department_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.department_shift_assignments
    ADD CONSTRAINT fk_department_shift_assignments_department_id FOREIGN KEY (department_id) REFERENCES hrm.departments(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: department_shift_assignments fk_department_shift_assignments_rotation_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.department_shift_assignments
    ADD CONSTRAINT fk_department_shift_assignments_rotation_id FOREIGN KEY (rotation_id) REFERENCES hrm.shift_rotations(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: department_shift_assignments fk_department_shift_assignments_shift_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.department_shift_assignments
    ADD CONSTRAINT fk_department_shift_assignments_shift_id FOREIGN KEY (shift_id) REFERENCES hrm.shifts(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: department_shift_assignments fk_department_shift_assignments_shift_policy_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.department_shift_assignments
    ADD CONSTRAINT fk_department_shift_assignments_shift_policy_id FOREIGN KEY (shift_policy_id) REFERENCES hrm.shift_policies(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: department_shift_assignments fk_department_shift_assignments_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.department_shift_assignments
    ADD CONSTRAINT fk_department_shift_assignments_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: department_shift_assignments fk_department_shift_assignments_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.department_shift_assignments
    ADD CONSTRAINT fk_department_shift_assignments_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: departments fk_departments_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.departments
    ADD CONSTRAINT fk_departments_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: departments fk_departments_head_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.departments
    ADD CONSTRAINT fk_departments_head_employee_id FOREIGN KEY (head_employee_id) REFERENCES hrm.employees(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: departments fk_departments_parent_department_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.departments
    ADD CONSTRAINT fk_departments_parent_department_id FOREIGN KEY (parent_department_id) REFERENCES hrm.departments(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: departments fk_departments_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.departments
    ADD CONSTRAINT fk_departments_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: departments fk_departments_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.departments
    ADD CONSTRAINT fk_departments_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: designations fk_designations_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.designations
    ADD CONSTRAINT fk_designations_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: designations fk_designations_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.designations
    ADD CONSTRAINT fk_designations_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: designations fk_designations_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.designations
    ADD CONSTRAINT fk_designations_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_documents fk_employee_documents_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_documents
    ADD CONSTRAINT fk_employee_documents_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_documents fk_employee_documents_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_documents
    ADD CONSTRAINT fk_employee_documents_employee_id FOREIGN KEY (employee_id) REFERENCES hrm.employees(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_documents fk_employee_documents_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_documents
    ADD CONSTRAINT fk_employee_documents_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_documents fk_employee_documents_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_documents
    ADD CONSTRAINT fk_employee_documents_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_documents fk_employee_documents_uploaded_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_documents
    ADD CONSTRAINT fk_employee_documents_uploaded_by_user_id FOREIGN KEY (uploaded_by_user_id) REFERENCES hrm.users(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_employment_details fk_employee_employment_details_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_employment_details
    ADD CONSTRAINT fk_employee_employment_details_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_employment_details fk_employee_employment_details_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_employment_details
    ADD CONSTRAINT fk_employee_employment_details_employee_id FOREIGN KEY (employee_id) REFERENCES hrm.employees(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_employment_details fk_employee_employment_details_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_employment_details
    ADD CONSTRAINT fk_employee_employment_details_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_employment_details fk_employee_employment_details_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_employment_details
    ADD CONSTRAINT fk_employee_employment_details_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_holiday_assignments fk_employee_holiday_assignments_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_holiday_assignments
    ADD CONSTRAINT fk_employee_holiday_assignments_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_holiday_assignments fk_employee_holiday_assignments_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_holiday_assignments
    ADD CONSTRAINT fk_employee_holiday_assignments_employee_id FOREIGN KEY (employee_id) REFERENCES hrm.employees(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_holiday_assignments fk_employee_holiday_assignments_holiday_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_holiday_assignments
    ADD CONSTRAINT fk_employee_holiday_assignments_holiday_id FOREIGN KEY (holiday_id) REFERENCES hrm.holidays(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_holiday_assignments fk_employee_holiday_assignments_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_holiday_assignments
    ADD CONSTRAINT fk_employee_holiday_assignments_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_holiday_assignments fk_employee_holiday_assignments_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_holiday_assignments
    ADD CONSTRAINT fk_employee_holiday_assignments_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_leave_balances fk_employee_leave_balances_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_leave_balances
    ADD CONSTRAINT fk_employee_leave_balances_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_leave_balances fk_employee_leave_balances_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_leave_balances
    ADD CONSTRAINT fk_employee_leave_balances_employee_id FOREIGN KEY (employee_id) REFERENCES hrm.employees(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_leave_balances fk_employee_leave_balances_leave_type_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_leave_balances
    ADD CONSTRAINT fk_employee_leave_balances_leave_type_id FOREIGN KEY (leave_type_id) REFERENCES hrm.leave_types(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_leave_balances fk_employee_leave_balances_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_leave_balances
    ADD CONSTRAINT fk_employee_leave_balances_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_leave_balances fk_employee_leave_balances_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_leave_balances
    ADD CONSTRAINT fk_employee_leave_balances_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_personal_details fk_employee_personal_details_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_personal_details
    ADD CONSTRAINT fk_employee_personal_details_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_personal_details fk_employee_personal_details_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_personal_details
    ADD CONSTRAINT fk_employee_personal_details_employee_id FOREIGN KEY (employee_id) REFERENCES hrm.employees(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_personal_details fk_employee_personal_details_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_personal_details
    ADD CONSTRAINT fk_employee_personal_details_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_personal_details fk_employee_personal_details_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_personal_details
    ADD CONSTRAINT fk_employee_personal_details_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_reporting_history fk_employee_reporting_history_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_reporting_history
    ADD CONSTRAINT fk_employee_reporting_history_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_reporting_history fk_employee_reporting_history_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_reporting_history
    ADD CONSTRAINT fk_employee_reporting_history_employee_id FOREIGN KEY (employee_id) REFERENCES hrm.employees(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_reporting_history fk_employee_reporting_history_new_manager_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_reporting_history
    ADD CONSTRAINT fk_employee_reporting_history_new_manager_id FOREIGN KEY (new_manager_id) REFERENCES hrm.employees(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_reporting_history fk_employee_reporting_history_previous_manager_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_reporting_history
    ADD CONSTRAINT fk_employee_reporting_history_previous_manager_id FOREIGN KEY (previous_manager_id) REFERENCES hrm.employees(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_reporting_history fk_employee_reporting_history_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_reporting_history
    ADD CONSTRAINT fk_employee_reporting_history_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_reporting_history fk_employee_reporting_history_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_reporting_history
    ADD CONSTRAINT fk_employee_reporting_history_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_salary_details fk_employee_salary_details_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_salary_details
    ADD CONSTRAINT fk_employee_salary_details_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_salary_details fk_employee_salary_details_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_salary_details
    ADD CONSTRAINT fk_employee_salary_details_employee_id FOREIGN KEY (employee_id) REFERENCES hrm.employees(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_salary_details fk_employee_salary_details_salary_structure_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_salary_details
    ADD CONSTRAINT fk_employee_salary_details_salary_structure_id FOREIGN KEY (salary_structure_id) REFERENCES hrm.salary_structures(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_salary_details fk_employee_salary_details_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_salary_details
    ADD CONSTRAINT fk_employee_salary_details_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_salary_details fk_employee_salary_details_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_salary_details
    ADD CONSTRAINT fk_employee_salary_details_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_shift_assignments fk_employee_shift_assignments_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_shift_assignments
    ADD CONSTRAINT fk_employee_shift_assignments_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_shift_assignments fk_employee_shift_assignments_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_shift_assignments
    ADD CONSTRAINT fk_employee_shift_assignments_employee_id FOREIGN KEY (employee_id) REFERENCES hrm.employees(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_shift_assignments fk_employee_shift_assignments_rotation_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_shift_assignments
    ADD CONSTRAINT fk_employee_shift_assignments_rotation_id FOREIGN KEY (rotation_id) REFERENCES hrm.shift_rotations(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_shift_assignments fk_employee_shift_assignments_shift_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_shift_assignments
    ADD CONSTRAINT fk_employee_shift_assignments_shift_id FOREIGN KEY (shift_id) REFERENCES hrm.shifts(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_shift_assignments fk_employee_shift_assignments_shift_policy_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_shift_assignments
    ADD CONSTRAINT fk_employee_shift_assignments_shift_policy_id FOREIGN KEY (shift_policy_id) REFERENCES hrm.shift_policies(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_shift_assignments fk_employee_shift_assignments_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_shift_assignments
    ADD CONSTRAINT fk_employee_shift_assignments_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_shift_assignments fk_employee_shift_assignments_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_shift_assignments
    ADD CONSTRAINT fk_employee_shift_assignments_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_status_history fk_employee_status_history_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_status_history
    ADD CONSTRAINT fk_employee_status_history_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_status_history fk_employee_status_history_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_status_history
    ADD CONSTRAINT fk_employee_status_history_employee_id FOREIGN KEY (employee_id) REFERENCES hrm.employees(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_status_history fk_employee_status_history_new_branch_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_status_history
    ADD CONSTRAINT fk_employee_status_history_new_branch_id FOREIGN KEY (new_branch_id) REFERENCES hrm.branches(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_status_history fk_employee_status_history_new_department_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_status_history
    ADD CONSTRAINT fk_employee_status_history_new_department_id FOREIGN KEY (new_department_id) REFERENCES hrm.departments(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_status_history fk_employee_status_history_previous_branch_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_status_history
    ADD CONSTRAINT fk_employee_status_history_previous_branch_id FOREIGN KEY (previous_branch_id) REFERENCES hrm.branches(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_status_history fk_employee_status_history_previous_department_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_status_history
    ADD CONSTRAINT fk_employee_status_history_previous_department_id FOREIGN KEY (previous_department_id) REFERENCES hrm.departments(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_status_history fk_employee_status_history_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_status_history
    ADD CONSTRAINT fk_employee_status_history_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employee_status_history fk_employee_status_history_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employee_status_history
    ADD CONSTRAINT fk_employee_status_history_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employees fk_employees_branch_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employees
    ADD CONSTRAINT fk_employees_branch_id FOREIGN KEY (branch_id) REFERENCES hrm.branches(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employees fk_employees_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employees
    ADD CONSTRAINT fk_employees_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employees fk_employees_department_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employees
    ADD CONSTRAINT fk_employees_department_id FOREIGN KEY (department_id) REFERENCES hrm.departments(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employees fk_employees_designation_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employees
    ADD CONSTRAINT fk_employees_designation_id FOREIGN KEY (designation_id) REFERENCES hrm.designations(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employees fk_employees_reporting_manager_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employees
    ADD CONSTRAINT fk_employees_reporting_manager_id FOREIGN KEY (reporting_manager_id) REFERENCES hrm.employees(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employees fk_employees_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employees
    ADD CONSTRAINT fk_employees_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: employees fk_employees_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.employees
    ADD CONSTRAINT fk_employees_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: expense_categories fk_expense_categories_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.expense_categories
    ADD CONSTRAINT fk_expense_categories_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: expense_categories fk_expense_categories_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.expense_categories
    ADD CONSTRAINT fk_expense_categories_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: expense_categories fk_expense_categories_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.expense_categories
    ADD CONSTRAINT fk_expense_categories_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: expense_claims fk_expense_claims_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.expense_claims
    ADD CONSTRAINT fk_expense_claims_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: expense_claims fk_expense_claims_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.expense_claims
    ADD CONSTRAINT fk_expense_claims_employee_id FOREIGN KEY (employee_id) REFERENCES hrm.employees(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: expense_claims fk_expense_claims_finance_decided_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.expense_claims
    ADD CONSTRAINT fk_expense_claims_finance_decided_by_user_id FOREIGN KEY (finance_decided_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: expense_claims fk_expense_claims_manager_decided_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.expense_claims
    ADD CONSTRAINT fk_expense_claims_manager_decided_by_user_id FOREIGN KEY (manager_decided_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: expense_claims fk_expense_claims_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.expense_claims
    ADD CONSTRAINT fk_expense_claims_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: expense_claims fk_expense_claims_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.expense_claims
    ADD CONSTRAINT fk_expense_claims_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: expense_items fk_expense_items_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.expense_items
    ADD CONSTRAINT fk_expense_items_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: expense_items fk_expense_items_expense_category_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.expense_items
    ADD CONSTRAINT fk_expense_items_expense_category_id FOREIGN KEY (expense_category_id) REFERENCES hrm.expense_categories(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: expense_items fk_expense_items_expense_claim_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.expense_items
    ADD CONSTRAINT fk_expense_items_expense_claim_id FOREIGN KEY (expense_claim_id) REFERENCES hrm.expense_claims(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: expense_items fk_expense_items_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.expense_items
    ADD CONSTRAINT fk_expense_items_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: expense_items fk_expense_items_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.expense_items
    ADD CONSTRAINT fk_expense_items_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: goals fk_goals_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.goals
    ADD CONSTRAINT fk_goals_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: goals fk_goals_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.goals
    ADD CONSTRAINT fk_goals_employee_id FOREIGN KEY (employee_id) REFERENCES hrm.employees(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: goals fk_goals_review_cycle_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.goals
    ADD CONSTRAINT fk_goals_review_cycle_id FOREIGN KEY (review_cycle_id) REFERENCES hrm.review_cycles(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: goals fk_goals_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.goals
    ADD CONSTRAINT fk_goals_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: goals fk_goals_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.goals
    ADD CONSTRAINT fk_goals_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: headcount_plans fk_headcount_plans_branch_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.headcount_plans
    ADD CONSTRAINT fk_headcount_plans_branch_id FOREIGN KEY (branch_id) REFERENCES hrm.branches(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: headcount_plans fk_headcount_plans_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.headcount_plans
    ADD CONSTRAINT fk_headcount_plans_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: headcount_plans fk_headcount_plans_department_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.headcount_plans
    ADD CONSTRAINT fk_headcount_plans_department_id FOREIGN KEY (department_id) REFERENCES hrm.departments(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: headcount_plans fk_headcount_plans_designation_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.headcount_plans
    ADD CONSTRAINT fk_headcount_plans_designation_id FOREIGN KEY (designation_id) REFERENCES hrm.designations(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: headcount_plans fk_headcount_plans_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.headcount_plans
    ADD CONSTRAINT fk_headcount_plans_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: headcount_plans fk_headcount_plans_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.headcount_plans
    ADD CONSTRAINT fk_headcount_plans_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: helpdesk_categories fk_helpdesk_categories_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.helpdesk_categories
    ADD CONSTRAINT fk_helpdesk_categories_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: helpdesk_categories fk_helpdesk_categories_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.helpdesk_categories
    ADD CONSTRAINT fk_helpdesk_categories_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: helpdesk_categories fk_helpdesk_categories_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.helpdesk_categories
    ADD CONSTRAINT fk_helpdesk_categories_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: helpdesk_comments fk_helpdesk_comments_author_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.helpdesk_comments
    ADD CONSTRAINT fk_helpdesk_comments_author_user_id FOREIGN KEY (author_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: helpdesk_comments fk_helpdesk_comments_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.helpdesk_comments
    ADD CONSTRAINT fk_helpdesk_comments_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: helpdesk_comments fk_helpdesk_comments_helpdesk_ticket_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.helpdesk_comments
    ADD CONSTRAINT fk_helpdesk_comments_helpdesk_ticket_id FOREIGN KEY (helpdesk_ticket_id) REFERENCES hrm.helpdesk_tickets(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: helpdesk_comments fk_helpdesk_comments_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.helpdesk_comments
    ADD CONSTRAINT fk_helpdesk_comments_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: helpdesk_comments fk_helpdesk_comments_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.helpdesk_comments
    ADD CONSTRAINT fk_helpdesk_comments_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: helpdesk_tickets fk_helpdesk_tickets_assignee_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.helpdesk_tickets
    ADD CONSTRAINT fk_helpdesk_tickets_assignee_user_id FOREIGN KEY (assignee_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: helpdesk_tickets fk_helpdesk_tickets_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.helpdesk_tickets
    ADD CONSTRAINT fk_helpdesk_tickets_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: helpdesk_tickets fk_helpdesk_tickets_helpdesk_category_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.helpdesk_tickets
    ADD CONSTRAINT fk_helpdesk_tickets_helpdesk_category_id FOREIGN KEY (helpdesk_category_id) REFERENCES hrm.helpdesk_categories(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: helpdesk_tickets fk_helpdesk_tickets_requester_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.helpdesk_tickets
    ADD CONSTRAINT fk_helpdesk_tickets_requester_employee_id FOREIGN KEY (requester_employee_id) REFERENCES hrm.employees(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: helpdesk_tickets fk_helpdesk_tickets_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.helpdesk_tickets
    ADD CONSTRAINT fk_helpdesk_tickets_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: helpdesk_tickets fk_helpdesk_tickets_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.helpdesk_tickets
    ADD CONSTRAINT fk_helpdesk_tickets_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: holiday_calendars fk_holiday_calendars_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.holiday_calendars
    ADD CONSTRAINT fk_holiday_calendars_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: holiday_calendars fk_holiday_calendars_state_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.holiday_calendars
    ADD CONSTRAINT fk_holiday_calendars_state_id FOREIGN KEY (state_id) REFERENCES hrm.states(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: holiday_calendars fk_holiday_calendars_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.holiday_calendars
    ADD CONSTRAINT fk_holiday_calendars_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: holiday_calendars fk_holiday_calendars_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.holiday_calendars
    ADD CONSTRAINT fk_holiday_calendars_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: holidays fk_holidays_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.holidays
    ADD CONSTRAINT fk_holidays_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: holidays fk_holidays_holiday_calendar_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.holidays
    ADD CONSTRAINT fk_holidays_holiday_calendar_id FOREIGN KEY (holiday_calendar_id) REFERENCES hrm.holiday_calendars(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: holidays fk_holidays_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.holidays
    ADD CONSTRAINT fk_holidays_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: holidays fk_holidays_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.holidays
    ADD CONSTRAINT fk_holidays_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: interviews fk_interviews_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.interviews
    ADD CONSTRAINT fk_interviews_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: interviews fk_interviews_interviewer_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.interviews
    ADD CONSTRAINT fk_interviews_interviewer_employee_id FOREIGN KEY (interviewer_employee_id) REFERENCES hrm.employees(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: interviews fk_interviews_job_application_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.interviews
    ADD CONSTRAINT fk_interviews_job_application_id FOREIGN KEY (job_application_id) REFERENCES hrm.job_applications(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: interviews fk_interviews_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.interviews
    ADD CONSTRAINT fk_interviews_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: interviews fk_interviews_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.interviews
    ADD CONSTRAINT fk_interviews_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: job_applications fk_job_applications_candidate_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.job_applications
    ADD CONSTRAINT fk_job_applications_candidate_id FOREIGN KEY (candidate_id) REFERENCES hrm.candidates(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: job_applications fk_job_applications_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.job_applications
    ADD CONSTRAINT fk_job_applications_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: job_applications fk_job_applications_hired_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.job_applications
    ADD CONSTRAINT fk_job_applications_hired_employee_id FOREIGN KEY (hired_employee_id) REFERENCES hrm.employees(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: job_applications fk_job_applications_job_opening_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.job_applications
    ADD CONSTRAINT fk_job_applications_job_opening_id FOREIGN KEY (job_opening_id) REFERENCES hrm.job_openings(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: job_applications fk_job_applications_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.job_applications
    ADD CONSTRAINT fk_job_applications_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: job_applications fk_job_applications_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.job_applications
    ADD CONSTRAINT fk_job_applications_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: job_openings fk_job_openings_branch_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.job_openings
    ADD CONSTRAINT fk_job_openings_branch_id FOREIGN KEY (branch_id) REFERENCES hrm.branches(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: job_openings fk_job_openings_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.job_openings
    ADD CONSTRAINT fk_job_openings_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: job_openings fk_job_openings_department_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.job_openings
    ADD CONSTRAINT fk_job_openings_department_id FOREIGN KEY (department_id) REFERENCES hrm.departments(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: job_openings fk_job_openings_designation_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.job_openings
    ADD CONSTRAINT fk_job_openings_designation_id FOREIGN KEY (designation_id) REFERENCES hrm.designations(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: job_openings fk_job_openings_hiring_manager_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.job_openings
    ADD CONSTRAINT fk_job_openings_hiring_manager_employee_id FOREIGN KEY (hiring_manager_employee_id) REFERENCES hrm.employees(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: job_openings fk_job_openings_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.job_openings
    ADD CONSTRAINT fk_job_openings_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: job_openings fk_job_openings_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.job_openings
    ADD CONSTRAINT fk_job_openings_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: knowledge_articles fk_knowledge_articles_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.knowledge_articles
    ADD CONSTRAINT fk_knowledge_articles_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: knowledge_articles fk_knowledge_articles_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.knowledge_articles
    ADD CONSTRAINT fk_knowledge_articles_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: knowledge_articles fk_knowledge_articles_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.knowledge_articles
    ADD CONSTRAINT fk_knowledge_articles_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: late_arrival_escalations fk_late_arrival_escalations_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.late_arrival_escalations
    ADD CONSTRAINT fk_late_arrival_escalations_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: late_arrival_escalations fk_late_arrival_escalations_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.late_arrival_escalations
    ADD CONSTRAINT fk_late_arrival_escalations_employee_id FOREIGN KEY (employee_id) REFERENCES hrm.employees(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: late_arrival_escalations fk_late_arrival_escalations_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.late_arrival_escalations
    ADD CONSTRAINT fk_late_arrival_escalations_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: late_arrival_escalations fk_late_arrival_escalations_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.late_arrival_escalations
    ADD CONSTRAINT fk_late_arrival_escalations_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: leave_applications fk_leave_applications_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_applications
    ADD CONSTRAINT fk_leave_applications_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: leave_applications fk_leave_applications_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_applications
    ADD CONSTRAINT fk_leave_applications_employee_id FOREIGN KEY (employee_id) REFERENCES hrm.employees(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: leave_applications fk_leave_applications_leave_type_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_applications
    ADD CONSTRAINT fk_leave_applications_leave_type_id FOREIGN KEY (leave_type_id) REFERENCES hrm.leave_types(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: leave_applications fk_leave_applications_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_applications
    ADD CONSTRAINT fk_leave_applications_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: leave_applications fk_leave_applications_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_applications
    ADD CONSTRAINT fk_leave_applications_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: leave_approvals fk_leave_approvals_approver_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_approvals
    ADD CONSTRAINT fk_leave_approvals_approver_user_id FOREIGN KEY (approver_user_id) REFERENCES hrm.users(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: leave_approvals fk_leave_approvals_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_approvals
    ADD CONSTRAINT fk_leave_approvals_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: leave_approvals fk_leave_approvals_leave_application_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_approvals
    ADD CONSTRAINT fk_leave_approvals_leave_application_id FOREIGN KEY (leave_application_id) REFERENCES hrm.leave_applications(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: leave_approvals fk_leave_approvals_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_approvals
    ADD CONSTRAINT fk_leave_approvals_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: leave_approvals fk_leave_approvals_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_approvals
    ADD CONSTRAINT fk_leave_approvals_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: leave_policies fk_leave_policies_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_policies
    ADD CONSTRAINT fk_leave_policies_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: leave_policies fk_leave_policies_leave_type_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_policies
    ADD CONSTRAINT fk_leave_policies_leave_type_id FOREIGN KEY (leave_type_id) REFERENCES hrm.leave_types(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: leave_policies fk_leave_policies_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_policies
    ADD CONSTRAINT fk_leave_policies_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: leave_policies fk_leave_policies_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_policies
    ADD CONSTRAINT fk_leave_policies_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: leave_transactions fk_leave_transactions_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_transactions
    ADD CONSTRAINT fk_leave_transactions_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: leave_transactions fk_leave_transactions_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_transactions
    ADD CONSTRAINT fk_leave_transactions_employee_id FOREIGN KEY (employee_id) REFERENCES hrm.employees(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: leave_transactions fk_leave_transactions_leave_application_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_transactions
    ADD CONSTRAINT fk_leave_transactions_leave_application_id FOREIGN KEY (leave_application_id) REFERENCES hrm.leave_applications(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: leave_transactions fk_leave_transactions_leave_type_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_transactions
    ADD CONSTRAINT fk_leave_transactions_leave_type_id FOREIGN KEY (leave_type_id) REFERENCES hrm.leave_types(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: leave_transactions fk_leave_transactions_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_transactions
    ADD CONSTRAINT fk_leave_transactions_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: leave_transactions fk_leave_transactions_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_transactions
    ADD CONSTRAINT fk_leave_transactions_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: leave_types fk_leave_types_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_types
    ADD CONSTRAINT fk_leave_types_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: leave_types fk_leave_types_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_types
    ADD CONSTRAINT fk_leave_types_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: leave_types fk_leave_types_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.leave_types
    ADD CONSTRAINT fk_leave_types_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: notification_recipients fk_notification_recipients_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.notification_recipients
    ADD CONSTRAINT fk_notification_recipients_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: notification_recipients fk_notification_recipients_notification_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.notification_recipients
    ADD CONSTRAINT fk_notification_recipients_notification_id FOREIGN KEY (notification_id) REFERENCES hrm.notifications(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: notification_recipients fk_notification_recipients_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.notification_recipients
    ADD CONSTRAINT fk_notification_recipients_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: notification_recipients fk_notification_recipients_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.notification_recipients
    ADD CONSTRAINT fk_notification_recipients_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: notification_recipients fk_notification_recipients_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.notification_recipients
    ADD CONSTRAINT fk_notification_recipients_user_id FOREIGN KEY (user_id) REFERENCES hrm.users(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: notification_settings fk_notification_settings_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.notification_settings
    ADD CONSTRAINT fk_notification_settings_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: notification_settings fk_notification_settings_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.notification_settings
    ADD CONSTRAINT fk_notification_settings_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: notification_settings fk_notification_settings_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.notification_settings
    ADD CONSTRAINT fk_notification_settings_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: notifications fk_notifications_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.notifications
    ADD CONSTRAINT fk_notifications_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: notifications fk_notifications_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.notifications
    ADD CONSTRAINT fk_notifications_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: notifications fk_notifications_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.notifications
    ADD CONSTRAINT fk_notifications_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: organization_hierarchy fk_organization_hierarchy_branch_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.organization_hierarchy
    ADD CONSTRAINT fk_organization_hierarchy_branch_id FOREIGN KEY (branch_id) REFERENCES hrm.branches(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: organization_hierarchy fk_organization_hierarchy_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.organization_hierarchy
    ADD CONSTRAINT fk_organization_hierarchy_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: organization_hierarchy fk_organization_hierarchy_department_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.organization_hierarchy
    ADD CONSTRAINT fk_organization_hierarchy_department_id FOREIGN KEY (department_id) REFERENCES hrm.departments(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: organization_hierarchy fk_organization_hierarchy_manager_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.organization_hierarchy
    ADD CONSTRAINT fk_organization_hierarchy_manager_employee_id FOREIGN KEY (manager_employee_id) REFERENCES hrm.employees(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: organization_hierarchy fk_organization_hierarchy_parent_node_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.organization_hierarchy
    ADD CONSTRAINT fk_organization_hierarchy_parent_node_id FOREIGN KEY (parent_node_id) REFERENCES hrm.organization_hierarchy(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: organization_hierarchy fk_organization_hierarchy_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.organization_hierarchy
    ADD CONSTRAINT fk_organization_hierarchy_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: organization_hierarchy fk_organization_hierarchy_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.organization_hierarchy
    ADD CONSTRAINT fk_organization_hierarchy_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: payroll_runs fk_payroll_runs_approved_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.payroll_runs
    ADD CONSTRAINT fk_payroll_runs_approved_by_user_id FOREIGN KEY (approved_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: payroll_runs fk_payroll_runs_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.payroll_runs
    ADD CONSTRAINT fk_payroll_runs_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: payroll_runs fk_payroll_runs_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.payroll_runs
    ADD CONSTRAINT fk_payroll_runs_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: payroll_runs fk_payroll_runs_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.payroll_runs
    ADD CONSTRAINT fk_payroll_runs_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: payroll_settings fk_payroll_settings_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.payroll_settings
    ADD CONSTRAINT fk_payroll_settings_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: payroll_settings fk_payroll_settings_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.payroll_settings
    ADD CONSTRAINT fk_payroll_settings_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: payroll_settings fk_payroll_settings_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.payroll_settings
    ADD CONSTRAINT fk_payroll_settings_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: payslip_lines fk_payslip_lines_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.payslip_lines
    ADD CONSTRAINT fk_payslip_lines_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: payslip_lines fk_payslip_lines_payslip_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.payslip_lines
    ADD CONSTRAINT fk_payslip_lines_payslip_id FOREIGN KEY (payslip_id) REFERENCES hrm.payslips(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: payslip_lines fk_payslip_lines_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.payslip_lines
    ADD CONSTRAINT fk_payslip_lines_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: payslip_lines fk_payslip_lines_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.payslip_lines
    ADD CONSTRAINT fk_payslip_lines_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: payslips fk_payslips_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.payslips
    ADD CONSTRAINT fk_payslips_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: payslips fk_payslips_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.payslips
    ADD CONSTRAINT fk_payslips_employee_id FOREIGN KEY (employee_id) REFERENCES hrm.employees(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: payslips fk_payslips_payroll_run_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.payslips
    ADD CONSTRAINT fk_payslips_payroll_run_id FOREIGN KEY (payroll_run_id) REFERENCES hrm.payroll_runs(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: payslips fk_payslips_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.payslips
    ADD CONSTRAINT fk_payslips_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: payslips fk_payslips_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.payslips
    ADD CONSTRAINT fk_payslips_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: performance_reviews fk_performance_reviews_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.performance_reviews
    ADD CONSTRAINT fk_performance_reviews_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: performance_reviews fk_performance_reviews_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.performance_reviews
    ADD CONSTRAINT fk_performance_reviews_employee_id FOREIGN KEY (employee_id) REFERENCES hrm.employees(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: performance_reviews fk_performance_reviews_review_cycle_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.performance_reviews
    ADD CONSTRAINT fk_performance_reviews_review_cycle_id FOREIGN KEY (review_cycle_id) REFERENCES hrm.review_cycles(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: performance_reviews fk_performance_reviews_reviewer_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.performance_reviews
    ADD CONSTRAINT fk_performance_reviews_reviewer_employee_id FOREIGN KEY (reviewer_employee_id) REFERENCES hrm.employees(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: performance_reviews fk_performance_reviews_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.performance_reviews
    ADD CONSTRAINT fk_performance_reviews_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: performance_reviews fk_performance_reviews_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.performance_reviews
    ADD CONSTRAINT fk_performance_reviews_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: platform_settings fk_platform_settings_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.platform_settings
    ADD CONSTRAINT fk_platform_settings_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: platform_settings fk_platform_settings_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.platform_settings
    ADD CONSTRAINT fk_platform_settings_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: raw_punch_logs fk_raw_punch_logs_batch_sync_log_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.raw_punch_logs
    ADD CONSTRAINT fk_raw_punch_logs_batch_sync_log_id FOREIGN KEY (batch_sync_log_id) REFERENCES hrm.biometric_sync_logs(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: raw_punch_logs fk_raw_punch_logs_biometric_machine_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.raw_punch_logs
    ADD CONSTRAINT fk_raw_punch_logs_biometric_machine_id FOREIGN KEY (biometric_machine_id) REFERENCES hrm.biometric_machines(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: raw_punch_logs fk_raw_punch_logs_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.raw_punch_logs
    ADD CONSTRAINT fk_raw_punch_logs_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: raw_punch_logs fk_raw_punch_logs_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.raw_punch_logs
    ADD CONSTRAINT fk_raw_punch_logs_employee_id FOREIGN KEY (employee_id) REFERENCES hrm.employees(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: raw_punch_logs fk_raw_punch_logs_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.raw_punch_logs
    ADD CONSTRAINT fk_raw_punch_logs_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: raw_punch_logs fk_raw_punch_logs_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.raw_punch_logs
    ADD CONSTRAINT fk_raw_punch_logs_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: refresh_tokens fk_refresh_tokens_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.refresh_tokens
    ADD CONSTRAINT fk_refresh_tokens_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: refresh_tokens fk_refresh_tokens_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.refresh_tokens
    ADD CONSTRAINT fk_refresh_tokens_user_id FOREIGN KEY (user_id) REFERENCES hrm.users(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: review_cycles fk_review_cycles_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.review_cycles
    ADD CONSTRAINT fk_review_cycles_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: review_cycles fk_review_cycles_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.review_cycles
    ADD CONSTRAINT fk_review_cycles_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: review_cycles fk_review_cycles_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.review_cycles
    ADD CONSTRAINT fk_review_cycles_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: role_permissions fk_role_permissions_permission_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.role_permissions
    ADD CONSTRAINT fk_role_permissions_permission_id FOREIGN KEY (permission_id) REFERENCES hrm.permissions(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: role_permissions fk_role_permissions_role_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.role_permissions
    ADD CONSTRAINT fk_role_permissions_role_id FOREIGN KEY (role_id) REFERENCES hrm.roles(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: roles fk_roles_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.roles
    ADD CONSTRAINT fk_roles_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: roles fk_roles_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.roles
    ADD CONSTRAINT fk_roles_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: roles fk_roles_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.roles
    ADD CONSTRAINT fk_roles_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: salary_components fk_salary_components_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.salary_components
    ADD CONSTRAINT fk_salary_components_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: salary_components fk_salary_components_salary_structure_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.salary_components
    ADD CONSTRAINT fk_salary_components_salary_structure_id FOREIGN KEY (salary_structure_id) REFERENCES hrm.salary_structures(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: salary_components fk_salary_components_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.salary_components
    ADD CONSTRAINT fk_salary_components_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: salary_components fk_salary_components_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.salary_components
    ADD CONSTRAINT fk_salary_components_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: salary_structures fk_salary_structures_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.salary_structures
    ADD CONSTRAINT fk_salary_structures_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: salary_structures fk_salary_structures_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.salary_structures
    ADD CONSTRAINT fk_salary_structures_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: salary_structures fk_salary_structures_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.salary_structures
    ADD CONSTRAINT fk_salary_structures_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: shift_assignment_history fk_shift_assignment_history_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shift_assignment_history
    ADD CONSTRAINT fk_shift_assignment_history_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: shift_assignment_history fk_shift_assignment_history_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shift_assignment_history
    ADD CONSTRAINT fk_shift_assignment_history_employee_id FOREIGN KEY (employee_id) REFERENCES hrm.employees(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: shift_assignment_history fk_shift_assignment_history_rotation_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shift_assignment_history
    ADD CONSTRAINT fk_shift_assignment_history_rotation_id FOREIGN KEY (rotation_id) REFERENCES hrm.shift_rotations(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: shift_assignment_history fk_shift_assignment_history_shift_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shift_assignment_history
    ADD CONSTRAINT fk_shift_assignment_history_shift_id FOREIGN KEY (shift_id) REFERENCES hrm.shifts(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: shift_assignment_history fk_shift_assignment_history_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shift_assignment_history
    ADD CONSTRAINT fk_shift_assignment_history_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: shift_assignment_history fk_shift_assignment_history_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shift_assignment_history
    ADD CONSTRAINT fk_shift_assignment_history_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: shift_policies fk_shift_policies_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shift_policies
    ADD CONSTRAINT fk_shift_policies_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: shift_policies fk_shift_policies_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shift_policies
    ADD CONSTRAINT fk_shift_policies_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: shift_policies fk_shift_policies_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shift_policies
    ADD CONSTRAINT fk_shift_policies_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: shift_rotation_slots fk_shift_rotation_slots_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shift_rotation_slots
    ADD CONSTRAINT fk_shift_rotation_slots_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: shift_rotation_slots fk_shift_rotation_slots_rotation_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shift_rotation_slots
    ADD CONSTRAINT fk_shift_rotation_slots_rotation_id FOREIGN KEY (rotation_id) REFERENCES hrm.shift_rotations(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: shift_rotation_slots fk_shift_rotation_slots_shift_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shift_rotation_slots
    ADD CONSTRAINT fk_shift_rotation_slots_shift_id FOREIGN KEY (shift_id) REFERENCES hrm.shifts(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: shift_rotation_slots fk_shift_rotation_slots_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shift_rotation_slots
    ADD CONSTRAINT fk_shift_rotation_slots_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: shift_rotation_slots fk_shift_rotation_slots_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shift_rotation_slots
    ADD CONSTRAINT fk_shift_rotation_slots_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: shift_rotations fk_shift_rotations_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shift_rotations
    ADD CONSTRAINT fk_shift_rotations_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: shift_rotations fk_shift_rotations_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shift_rotations
    ADD CONSTRAINT fk_shift_rotations_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: shift_rotations fk_shift_rotations_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shift_rotations
    ADD CONSTRAINT fk_shift_rotations_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: shifts fk_shifts_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shifts
    ADD CONSTRAINT fk_shifts_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: shifts fk_shifts_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shifts
    ADD CONSTRAINT fk_shifts_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: shifts fk_shifts_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.shifts
    ADD CONSTRAINT fk_shifts_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: states fk_states_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.states
    ADD CONSTRAINT fk_states_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: states fk_states_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.states
    ADD CONSTRAINT fk_states_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: states fk_states_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.states
    ADD CONSTRAINT fk_states_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: tenant_configuration_history fk_tenant_configuration_history_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.tenant_configuration_history
    ADD CONSTRAINT fk_tenant_configuration_history_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: tenant_configuration_history fk_tenant_configuration_history_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.tenant_configuration_history
    ADD CONSTRAINT fk_tenant_configuration_history_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: tenant_configuration_history fk_tenant_configuration_history_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.tenant_configuration_history
    ADD CONSTRAINT fk_tenant_configuration_history_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: tenants fk_tenants_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.tenants
    ADD CONSTRAINT fk_tenants_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: tenants fk_tenants_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.tenants
    ADD CONSTRAINT fk_tenants_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: training_courses fk_training_courses_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.training_courses
    ADD CONSTRAINT fk_training_courses_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: training_courses fk_training_courses_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.training_courses
    ADD CONSTRAINT fk_training_courses_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: training_courses fk_training_courses_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.training_courses
    ADD CONSTRAINT fk_training_courses_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: training_enrollments fk_training_enrollments_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.training_enrollments
    ADD CONSTRAINT fk_training_enrollments_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: training_enrollments fk_training_enrollments_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.training_enrollments
    ADD CONSTRAINT fk_training_enrollments_employee_id FOREIGN KEY (employee_id) REFERENCES hrm.employees(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: training_enrollments fk_training_enrollments_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.training_enrollments
    ADD CONSTRAINT fk_training_enrollments_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: training_enrollments fk_training_enrollments_training_session_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.training_enrollments
    ADD CONSTRAINT fk_training_enrollments_training_session_id FOREIGN KEY (training_session_id) REFERENCES hrm.training_sessions(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: training_enrollments fk_training_enrollments_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.training_enrollments
    ADD CONSTRAINT fk_training_enrollments_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: training_sessions fk_training_sessions_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.training_sessions
    ADD CONSTRAINT fk_training_sessions_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: training_sessions fk_training_sessions_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.training_sessions
    ADD CONSTRAINT fk_training_sessions_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: training_sessions fk_training_sessions_training_course_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.training_sessions
    ADD CONSTRAINT fk_training_sessions_training_course_id FOREIGN KEY (training_course_id) REFERENCES hrm.training_courses(id) ON DELETE RESTRICT DEFERRABLE INITIALLY DEFERRED;


--
-- Name: training_sessions fk_training_sessions_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.training_sessions
    ADD CONSTRAINT fk_training_sessions_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: user_roles fk_user_roles_role_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.user_roles
    ADD CONSTRAINT fk_user_roles_role_id FOREIGN KEY (role_id) REFERENCES hrm.roles(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: user_roles fk_user_roles_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.user_roles
    ADD CONSTRAINT fk_user_roles_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: user_roles fk_user_roles_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.user_roles
    ADD CONSTRAINT fk_user_roles_user_id FOREIGN KEY (user_id) REFERENCES hrm.users(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: users fk_users_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.users
    ADD CONSTRAINT fk_users_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: users fk_users_employee_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.users
    ADD CONSTRAINT fk_users_employee_id FOREIGN KEY (employee_id) REFERENCES hrm.employees(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: users fk_users_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.users
    ADD CONSTRAINT fk_users_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: users fk_users_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.users
    ADD CONSTRAINT fk_users_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: weekly_off_configurations fk_weekly_off_configurations_created_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.weekly_off_configurations
    ADD CONSTRAINT fk_weekly_off_configurations_created_by_user_id FOREIGN KEY (created_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- Name: weekly_off_configurations fk_weekly_off_configurations_tenant_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.weekly_off_configurations
    ADD CONSTRAINT fk_weekly_off_configurations_tenant_id FOREIGN KEY (tenant_id) REFERENCES hrm.tenants(id) ON DELETE CASCADE DEFERRABLE INITIALLY DEFERRED;


--
-- Name: weekly_off_configurations fk_weekly_off_configurations_updated_by_user_id; Type: FK CONSTRAINT; Schema: hrm; Owner: -
--

ALTER TABLE ONLY hrm.weekly_off_configurations
    ADD CONSTRAINT fk_weekly_off_configurations_updated_by_user_id FOREIGN KEY (updated_by_user_id) REFERENCES hrm.users(id) ON DELETE SET NULL DEFERRABLE INITIALLY DEFERRED;


--
-- PostgreSQL database dump complete
--

-- Keep application data private from PostgreSQL PUBLIC and Supabase browser roles.
REVOKE ALL ON SCHEMA hrm FROM PUBLIC;
REVOKE ALL ON ALL TABLES IN SCHEMA hrm FROM PUBLIC;
REVOKE ALL ON ALL SEQUENCES IN SCHEMA hrm FROM PUBLIC;
REVOKE ALL ON ALL FUNCTIONS IN SCHEMA hrm FROM PUBLIC;
ALTER DEFAULT PRIVILEGES IN SCHEMA hrm REVOKE ALL ON TABLES FROM PUBLIC;
ALTER DEFAULT PRIVILEGES IN SCHEMA hrm REVOKE ALL ON SEQUENCES FROM PUBLIC;
ALTER DEFAULT PRIVILEGES IN SCHEMA hrm REVOKE ALL ON FUNCTIONS FROM PUBLIC;

DO $supabase_role_hardening$
DECLARE
    role_name text;
BEGIN
    FOREACH role_name IN ARRAY ARRAY['anon', 'authenticated', 'service_role'] LOOP
        IF EXISTS (SELECT 1 FROM pg_catalog.pg_roles WHERE rolname = role_name) THEN
            EXECUTE format('REVOKE ALL ON SCHEMA hrm FROM %I', role_name);
            EXECUTE format('REVOKE ALL ON ALL TABLES IN SCHEMA hrm FROM %I', role_name);
            EXECUTE format('REVOKE ALL ON ALL SEQUENCES IN SCHEMA hrm FROM %I', role_name);
            EXECUTE format('REVOKE ALL ON ALL FUNCTIONS IN SCHEMA hrm FROM %I', role_name);
            EXECUTE format('ALTER DEFAULT PRIVILEGES IN SCHEMA hrm REVOKE ALL ON TABLES FROM %I', role_name);
            EXECUTE format('ALTER DEFAULT PRIVILEGES IN SCHEMA hrm REVOKE ALL ON SEQUENCES FROM %I', role_name);
            EXECUTE format('ALTER DEFAULT PRIVILEGES IN SCHEMA hrm REVOKE ALL ON FUNCTIONS FROM %I', role_name);
        END IF;
    END LOOP;
END
$supabase_role_hardening$;

COMMENT ON SCHEMA hrm IS 'Private HRMS application schema; never expose through PostgREST.';

COMMIT;
