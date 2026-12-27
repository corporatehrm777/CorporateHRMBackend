package com.hrm.api.accesscontrol.service;

import com.hrm.api.platform.dto.PlatformDtos.PasswordRules;
import com.hrm.api.platform.service.PlatformSettingsService;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Single password rule set for every way an account gets a password (create, onboard, change,
 * admin reset). The rules come from platform settings, so the Super Admin can change them (PND-011).
 */
@Component
public class PasswordPolicy {

    private final PlatformSettingsService platformSettings;

    public PasswordPolicy(PlatformSettingsService platformSettings) {
        this.platformSettings = platformSettings;
    }

    public Result<Void> check(String rawPassword) {
        PasswordRules rules = platformSettings.current().password();
        if (rawPassword == null || rawPassword.length() < rules.minLength() || rawPassword.length() > rules.maxLength()) {
            return weak("Password must be between " + rules.minLength() + " and " + rules.maxLength() + " characters.");
        }
        List<String> missing = new ArrayList<>();
        if (rawPassword.chars().noneMatch(Character::isLetter)) {
            missing.add("a letter");
        }
        if (rules.requireUppercase() && rawPassword.chars().noneMatch(Character::isUpperCase)) {
            missing.add("an uppercase letter");
        }
        if (rules.requireLowercase() && rawPassword.chars().noneMatch(Character::isLowerCase)) {
            missing.add("a lowercase letter");
        }
        if (rules.requireDigit() && rawPassword.chars().noneMatch(Character::isDigit)) {
            missing.add("a digit");
        }
        if (rules.requireSpecial() && rawPassword.chars().allMatch(Character::isLetterOrDigit)) {
            missing.add("a special character");
        }
        return missing.isEmpty() ? Result.ok() : weak("Password must contain " + String.join(", ", missing) + ".");
    }

    private static Result<Void> weak(String message) {
        return Result.failure(DomainError.validation("Auth.WeakPassword", message));
    }
}
