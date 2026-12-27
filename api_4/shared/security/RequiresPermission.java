package com.hrm.api.shared.security;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Type-safe, declarative authorization: the caller needs at least one of the listed permissions
 * (SuperAdmin implicitly has all). Use {@link PermissionsCatalog} constants, never string literals.
 */
@Target({ElementType.METHOD, ElementType.TYPE})
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RequiresPermission {

    /** Any-of permission codes. */
    String[] value();
}
