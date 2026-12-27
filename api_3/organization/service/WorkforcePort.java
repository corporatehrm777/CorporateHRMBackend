package com.hrm.api.organization.service;

import java.util.Map;
import java.util.UUID;

/**
 * Port implemented by the employees module. Organization shows head counts and validates heads of
 * department without depending on employees (keeps the module graph acyclic).
 */
public interface WorkforcePort {

    Map<UUID, Long> headcountByBranch(UUID tenantId);

    Map<UUID, Long> headcountByDepartment(UUID tenantId);

    Map<UUID, Long> headcountByDesignation(UUID tenantId);

    boolean employeeExists(UUID tenantId, UUID employeeId);
}
