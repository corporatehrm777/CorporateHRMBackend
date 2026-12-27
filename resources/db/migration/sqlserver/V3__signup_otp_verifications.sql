-- Email OTP verification challenges for self-service company-code signup.
create table signup_otp_verifications (
    id uniqueidentifier not null,
    row_version bigint,
    tenant_id uniqueidentifier not null,
    full_name nvarchar(200) not null,
    email nvarchar(200) not null,
    password_hash nvarchar(255) not null,
    otp_hash nvarchar(128) not null,
    attempts int not null,
    created_at_utc datetimeoffset(6) not null,
    expires_at_utc datetimeoffset(6) not null,
    consumed_at_utc datetimeoffset(6),
    primary key (id)
);

create index ix_signup_otp_email_created on signup_otp_verifications (email, created_at_utc);
