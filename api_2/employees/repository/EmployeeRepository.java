package com.hrm.api.employees.repository;

import com.hrm.api.employees.domain.Employee;
import com.hrm.api.employees.domain.EmployeeEnums;
import com.hrm.api.shared.persistence.IdCount;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Soft-deleted rows are excluded by {@code @SQLRestriction} on the entity. Every query starts with
 * {@code tenant_id} so it is served by the composite indexes declared on {@link Employee}.
 */
public interface EmployeeRepository extends JpaRepository<Employee, UUID> {

    Optional<Employee> findByIdAndTenantId(UUID id, UUID tenantId);

    boolean existsByIdAndTenantId(UUID id, UUID tenantId);

    boolean existsByTenantIdAndEmployeeCode(UUID tenantId, String employeeCode);

    boolean existsByIdAndTenantIdAndReportingManagerId(UUID id, UUID tenantId, UUID managerId);

    List<Employee> findAllByTenantIdOrderByFullNameAsc(UUID tenantId);

    List<Employee> findAllByTenantIdAndIdIn(UUID tenantId, Collection<UUID> ids);

    List<Employee> findAllByTenantIdAndReportingManagerId(UUID tenantId, UUID managerId);

    List<Employee> findAllByTenantIdAndBiometricEmployeeCodeIn(UUID tenantId, Collection<String> codes);

    String SEARCH_WHERE = """
        where e.tenantId = :tenantId
          and (:allVisible = true or e.id = :viewerId or (:teamVisible = true and e.reportingManagerId = :viewerId))
          and (:branchId is null or e.branchId = :branchId)
          and (:departmentId is null or e.departmentId = :departmentId)
          and (:designationId is null or e.designationId = :designationId)
          and (:status is null or d.employmentStatus = :status)
          and (:prefix is null
               or lower(e.fullName) like :prefix escape '!'
               or lower(e.employeeCode) like :prefix escape '!'
               or lower(e.workEmail) like :prefix escape '!')
        """;

    /** Index-friendly prefix search (name, code or email) with visibility scoping and DB paging. */
    @Query(value = """
        select new com.hrm.api.employees.repository.EmployeeSearchRow(
            e.id, e.employeeCode, e.fullName, e.workEmail, e.biometricEmployeeCode, e.branchId, e.departmentId,
            e.designationId, e.reportingManagerId, e.attendanceProcessingEnabled,
            d.employmentType, d.employmentStatus, d.probationStatus, d.joiningDate)
        from Employee e join EmployeeEmploymentDetail d on d.employeeId = e.id
        """ + SEARCH_WHERE,
        countQuery = "select count(e) from Employee e join EmployeeEmploymentDetail d on d.employeeId = e.id " + SEARCH_WHERE)
    Page<EmployeeSearchRow> search(
        @Param("tenantId") UUID tenantId,
        @Param("allVisible") boolean allVisible,
        @Param("teamVisible") boolean teamVisible,
        @Param("viewerId") UUID viewerId,
        @Param("branchId") UUID branchId,
        @Param("departmentId") UUID departmentId,
        @Param("designationId") UUID designationId,
        @Param("status") EmployeeEnums.EmploymentStatus status,
        @Param("prefix") String prefix,
        Pageable pageable);

    @Query("""
        select new com.hrm.api.employees.repository.EmployeeProfileRow(
            e.id, e.employeeCode, e.fullName, e.workEmail, e.branchId, e.departmentId, e.designationId, e.reportingManagerId,
            p.dateOfBirth, p.showBirthdayToPeers, p.showAnniversaryToPeers,
            d.joiningDate, d.exitDate, d.employmentType, d.employmentStatus, d.probationStatus)
        from Employee e
            left join EmployeePersonalDetail p on p.employeeId = e.id
            left join EmployeeEmploymentDetail d on d.employeeId = e.id
        where e.tenantId = :tenantId
          and (:branchId is null or e.branchId = :branchId)
          and (:departmentId is null or e.departmentId = :departmentId)
        order by e.fullName
        """)
    List<EmployeeProfileRow> findProfiles(
        @Param("tenantId") UUID tenantId, @Param("branchId") UUID branchId, @Param("departmentId") UUID departmentId);

    @Query("""
        select new com.hrm.api.employees.repository.EmployeeProfileRow(
            e.id, e.employeeCode, e.fullName, e.workEmail, e.branchId, e.departmentId, e.designationId, e.reportingManagerId,
            p.dateOfBirth, p.showBirthdayToPeers, p.showAnniversaryToPeers,
            d.joiningDate, d.exitDate, d.employmentType, d.employmentStatus, d.probationStatus)
        from Employee e
            left join EmployeePersonalDetail p on p.employeeId = e.id
            left join EmployeeEmploymentDetail d on d.employeeId = e.id
        where e.tenantId = :tenantId and e.id = :employeeId
        """)
    Optional<EmployeeProfileRow> findProfile(@Param("tenantId") UUID tenantId, @Param("employeeId") UUID employeeId);

    @Query("select e.branchId as id, count(e) as total from Employee e where e.tenantId = :tenantId group by e.branchId")
    List<IdCount> countByBranch(@Param("tenantId") UUID tenantId);

    @Query("select e.departmentId as id, count(e) as total from Employee e where e.tenantId = :tenantId group by e.departmentId")
    List<IdCount> countByDepartment(@Param("tenantId") UUID tenantId);

    @Query("select e.designationId as id, count(e) as total from Employee e where e.tenantId = :tenantId group by e.designationId")
    List<IdCount> countByDesignation(@Param("tenantId") UUID tenantId);

    @Query("select e.tenantId as id, count(e) as total from Employee e where e.tenantId in :tenantIds group by e.tenantId")
    List<IdCount> countByTenantIds(@Param("tenantIds") Collection<UUID> tenantIds);
}
