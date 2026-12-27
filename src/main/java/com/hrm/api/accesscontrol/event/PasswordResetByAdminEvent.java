package com.hrm.api.accesscontrol.event;

import java.util.UUID;

/** Published when an administrator resets a user's password; the auth module signs the user out everywhere. */
public record PasswordResetByAdminEvent(UUID userId) {}
