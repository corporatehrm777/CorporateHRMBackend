-- V9: PND-011 approved password policy. Rows seeded before the decision get the same complexity rules
-- as new installations: at least one uppercase letter, one lowercase letter, one digit and one special
-- character. Length, lockout and other platform settings are unchanged.
update platform_settings set password_require_uppercase = true, password_require_lowercase = true,
    password_require_digit = true, password_require_special = true;
