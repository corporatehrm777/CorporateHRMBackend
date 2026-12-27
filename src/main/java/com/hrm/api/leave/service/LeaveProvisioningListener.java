package com.hrm.api.leave.service;

import com.hrm.api.leave.domain.LeaveEnums;
import com.hrm.api.leave.domain.LeavePolicy;
import com.hrm.api.leave.domain.LeaveType;
import com.hrm.api.leave.repository.LeavePolicyRepository;
import com.hrm.api.leave.repository.LeaveTypeRepository;
import com.hrm.api.shared.config.HrmProperties;
import com.hrm.api.tenants.event.TenantCreatedEvent;
import java.util.Locale;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Seeds the configured leave types (SRS 8 "proposed leave types", PND-008) with one generic policy
 * each for a new tenant. Approval levels stay empty so the company default chain applies.
 */
@Component
public class LeaveProvisioningListener {

    private final LeaveTypeRepository typeRepository;
    private final LeavePolicyRepository policyRepository;
    private final HrmProperties.Provisioning provisioning;

    public LeaveProvisioningListener(LeaveTypeRepository typeRepository, LeavePolicyRepository policyRepository, HrmProperties properties) {
        this.typeRepository = typeRepository;
        this.policyRepository = policyRepository;
        this.provisioning = properties.provisioning();
        provisioning.leaveTypesOrEmpty().forEach(seed -> LeaveEnums.LeaveAccrualFrequency.valueOf(seed.accrualFrequency()));
    }

    @EventListener
    public void onTenantCreated(TenantCreatedEvent event) {
        for (HrmProperties.Provisioning.LeaveTypeSeed seed : provisioning.leaveTypesOrEmpty()) {
            LeaveType type = new LeaveType();
            type.setTenantId(event.tenantId());
            type.setCode(seed.code().trim().toUpperCase(Locale.ROOT));
            type.setName(seed.name().trim());
            type.setPaid(seed.paid());
            type.setRequiresDocument(seed.requiresDocument());
            type.setActive(true);
            typeRepository.save(type);

            LeavePolicy policy = new LeavePolicy();
            policy.setTenantId(event.tenantId());
            policy.setLeaveTypeId(type.getId());
            policy.setName(type.getName() + " Policy");
            policy.setAnnualEntitlement(seed.annualEntitlement());
            policy.setAccrualFrequency(LeaveEnums.LeaveAccrualFrequency.valueOf(seed.accrualFrequency()));
            policy.setMaxCarryForward(seed.maxCarryForward());
            policy.setAllowHalfDay(seed.allowHalfDay());
            policy.setAllowCancellationAfterApproval(true);
            policy.setMinNoticeDays(seed.minNoticeDays());
            policyRepository.save(policy);
        }
    }
}
