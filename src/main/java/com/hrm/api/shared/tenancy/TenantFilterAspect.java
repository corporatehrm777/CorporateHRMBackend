package com.hrm.api.shared.tenancy;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.hibernate.Session;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Defense in depth for tenant isolation: enables the Hibernate {@code tenantFilter} on every
 * service call. Ordered last so it runs inside the transaction opened by the transaction
 * interceptor (see JpaConfig). Repository queries still take {@code tenantId} explicitly so the
 * composite indexes that start with {@code tenant_id} are used.
 */
@Aspect
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class TenantFilterAspect {

    @PersistenceContext
    private EntityManager entityManager;

    @Around("within(@org.springframework.stereotype.Service *)")
    public Object applyTenantFilter(ProceedingJoinPoint joinPoint) throws Throwable {
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            TenantFilterSupport.apply(entityManager.unwrap(Session.class));
        }
        return joinPoint.proceed();
    }
}
