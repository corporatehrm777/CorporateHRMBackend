package com.hrm.api.organization.service;

import com.hrm.api.organization.domain.State;
import com.hrm.api.organization.repository.StateRepository;
import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.tenants.event.TenantCreatedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Seeds the configured default state list ({@code hrm.provisioning.states}) for every newly created
 * tenant, in the same transaction as the tenant. Each company edits its own copy afterwards.
 */
@Component
public class TenantProvisioningListener {

    private final StateRepository stateRepository;
    private final HrmProperties.Provisioning provisioning;

    public TenantProvisioningListener(StateRepository stateRepository, HrmProperties properties) {
        this.stateRepository = stateRepository;
        this.provisioning = properties.provisioning();
    }

    @EventListener
    public void onTenantCreated(TenantCreatedEvent event) {
        for (HrmProperties.Provisioning.StateSeed seed : provisioning.statesOrEmpty()) {
            State state = new State();
            state.setTenantId(event.tenantId());
            state.setCode(seed.code().trim().toUpperCase(java.util.Locale.ROOT));
            state.setName(seed.name().trim());
            state.setCountry(seed.country() == null || seed.country().isBlank() ? event.country() : seed.country().trim());
            stateRepository.save(state);
        }
    }
}
