package com.hrm.api.shared.persistence;

import java.util.function.Supplier;

import jakarta.persistence.OptimisticLockException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Component;

import com.hrm.api.shared.config.HrmProperties;

/**
 * Re-runs a transactional call that lost an optimistic-lock race. Call it from outside the
 * transaction (each attempt must go through the service proxy so it gets a fresh transaction).
 */
@Component
public class ConcurrencyRetry {

    private static final Logger log = LoggerFactory.getLogger(ConcurrencyRetry.class);

    private final int maxAttempts;

    public ConcurrencyRetry(HrmProperties properties) {
        this.maxAttempts = properties.limits().concurrencyRetryAttempts();
    }

    public <T> T run(String operation, Supplier<T> work) {
        for (int attempt = 1; ; attempt++) {
            try {
                return work.get();
            } catch (ObjectOptimisticLockingFailureException | OptimisticLockException ex) {
                if (attempt >= maxAttempts) {
                    throw ex;
                }
                log.info("{} hit a concurrent update; retrying ({}/{})", operation, attempt + 1, maxAttempts);
            }
        }
    }
}
