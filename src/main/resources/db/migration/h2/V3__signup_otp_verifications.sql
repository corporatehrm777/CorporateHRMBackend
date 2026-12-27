-- Email OTP verification challenges for self-service company-code signup.
create table signup_otp_verifications (
    id uuid not null,
    row_version bigint,
    tenant_id uuid not null,
    full_name varchar(200) not null,
    email varchar(200) not null,
    password_hash varchar(255) not null,
    otp_hash varchar(128) not null,
    attempts integer not null,
    created_at_utc timestamp(6) with time zone not null,
    expires_at_utc timestamp(6) with time zone not null,
    consumed_at_utc timestamp(6) with time zone,
    primary key (id)
);

create index ix_signup_otp_email_created on signup_otp_verifications (email, created_at_utc);
