-- V10: case-insensitive employee search. The directory search compares lower(column) LIKE 'prefix%'
-- because PostgreSQL collations are case-sensitive; the V6 pattern indexes are replaced by indexes on
-- the same lower() expressions so the prefix search stays index-backed.
drop index if exists ix_employees_tenant_name_pattern;
drop index if exists ix_employees_tenant_code_pattern;
drop index if exists ix_employees_tenant_email_pattern;
create index ix_employees_tenant_name_pattern
    on employees (tenant_id, lower(full_name) varchar_pattern_ops);
create index ix_employees_tenant_code_pattern
    on employees (tenant_id, lower(employee_code) varchar_pattern_ops);
create index ix_employees_tenant_email_pattern
    on employees (tenant_id, lower(work_email) varchar_pattern_ops);
