-- Enforce SHF-016 at the database boundary as well as in the service.
create extension if not exists btree_gist;

alter table company_default_shift add constraint ex_company_shift_dates
    exclude using gist (
        tenant_id with =,
        daterange(effective_from, coalesce(effective_to + 1, 'infinity'::date), '[)') with &&
    ) where (is_active) deferrable initially deferred;

alter table branch_shift_assignments add constraint ex_branch_shift_dates
    exclude using gist (
        tenant_id with =,
        branch_id with =,
        daterange(effective_from, coalesce(effective_to + 1, 'infinity'::date), '[)') with &&
    ) where (is_active) deferrable initially deferred;

alter table department_shift_assignments add constraint ex_department_shift_dates
    exclude using gist (
        tenant_id with =,
        department_id with =,
        daterange(effective_from, coalesce(effective_to + 1, 'infinity'::date), '[)') with &&
    ) where (is_active) deferrable initially deferred;

alter table employee_shift_assignments add constraint ex_employee_shift_dates
    exclude using gist (
        tenant_id with =,
        employee_id with =,
        daterange(effective_from, coalesce(effective_to + 1, 'infinity'::date), '[)') with &&
    ) where (is_active) deferrable initially deferred;
