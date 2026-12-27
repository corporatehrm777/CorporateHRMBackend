package com.hrm.api.shifts.service;

import com.hrm.api.shared.audit.AuditService;
import com.hrm.api.shared.domain.DomainError;
import com.hrm.api.shared.domain.Result;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shifts.domain.Shift;
import com.hrm.api.shifts.domain.ShiftEnums;
import com.hrm.api.shifts.domain.ShiftRotation;
import com.hrm.api.shifts.domain.ShiftRotationSlot;
import com.hrm.api.shifts.dto.ShiftDtos.SaveShiftRotationRequest;
import com.hrm.api.shifts.dto.ShiftDtos.ShiftRotationDto;
import com.hrm.api.shifts.dto.ShiftDtos.ShiftRotationSlotDto;
import com.hrm.api.shifts.event.ShiftScheduleChangedEvent;
import com.hrm.api.shifts.repository.ShiftRepository;
import com.hrm.api.shifts.repository.ShiftRotationRepository;
import com.hrm.api.shifts.repository.ShiftRotationSlotRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Rotational shift patterns (SHF-012), assignable at any level like a fixed shift. */
@Service
public class ShiftRotationService {

    private final ShiftRotationRepository rotationRepository;
    private final ShiftRotationSlotRepository slotRepository;
    private final ShiftRepository shiftRepository;
    private final ShiftAssignmentService assignments;
    private final AuditService auditService;
    private final ApplicationEventPublisher events;

    public ShiftRotationService(
        ShiftRotationRepository rotationRepository,
        ShiftRotationSlotRepository slotRepository,
        ShiftRepository shiftRepository,
        ShiftAssignmentService assignments,
        AuditService auditService,
        ApplicationEventPublisher events
    ) {
        this.rotationRepository = rotationRepository;
        this.slotRepository = slotRepository;
        this.shiftRepository = shiftRepository;
        this.assignments = assignments;
        this.auditService = auditService;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<ShiftRotationDto> getRotations() {
        UUID tenantId = TenantContext.requireTenantId();
        Map<UUID, Shift> shifts = shifts(tenantId);
        Map<UUID, List<ShiftRotationSlot>> slots = slotRepository.findAllByTenantIdOrderByRotationIdAscSlotIndexAsc(tenantId).stream()
            .collect(Collectors.groupingBy(ShiftRotationSlot::getRotationId));
        return rotationRepository.findAllByTenantIdOrderByNameAsc(tenantId).stream()
            .map(r -> toDto(r, slots.getOrDefault(r.getId(), List.of()), shifts))
            .toList();
    }

    @Transactional
    public Result<ShiftRotationDto> createRotation(SaveShiftRotationRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        String code = ShiftService.normalizeCode(req.code());
        if (rotationRepository.findByTenantIdAndCode(tenantId, code).isPresent()) {
            return Result.failure(DomainError.conflict("SHF-027", "Rotation code '" + code + "' already exists."));
        }
        Result<Void> valid = validateSlots(tenantId, req.slotShiftIds());
        if (valid.isFailure()) {
            return valid.propagateFailure();
        }
        ShiftRotation r = new ShiftRotation();
        r.setTenantId(tenantId);
        apply(r, req, code);
        rotationRepository.save(r);
        List<ShiftRotationSlot> slots = saveSlots(tenantId, r.getId(), req.slotShiftIds());
        ShiftRotationDto dto = toDto(r, slots, shifts(tenantId));
        auditService.record(tenantId, "ShiftRotation", r.getId(), "Create", null, dto);
        return Result.success(dto);
    }

    @Transactional
    public Result<ShiftRotationDto> updateRotation(UUID id, SaveShiftRotationRequest req) {
        UUID tenantId = TenantContext.requireTenantId();
        ShiftRotation r = rotationRepository.findByIdAndTenantId(id, tenantId).orElse(null);
        if (r == null) {
            return Result.failure(DomainError.notFound("SHF-025", "Rotation not found."));
        }
        String code = ShiftService.normalizeCode(req.code());
        if (rotationRepository.findByTenantIdAndCode(tenantId, code).filter(other -> !other.getId().equals(id)).isPresent()) {
            return Result.failure(DomainError.conflict("SHF-027", "Rotation code '" + code + "' already exists."));
        }
        if (r.isActive() && !req.isActive() && assignments.isRotationInUse(tenantId, id)) {
            return Result.failure(DomainError.conflict("SHF-028", "Rotation is used by active assignments; end them before deactivating it."));
        }
        Result<Void> valid = validateSlots(tenantId, req.slotShiftIds());
        if (valid.isFailure()) {
            return valid.propagateFailure();
        }
        Map<UUID, Shift> shifts = shifts(tenantId);
        ShiftRotationDto before = toDto(r, slotRepository.findAllByTenantIdAndRotationIdOrderBySlotIndexAsc(tenantId, id), shifts);
        apply(r, req, code);
        slotRepository.deleteAllForRotation(tenantId, id);
        slotRepository.flush();
        List<ShiftRotationSlot> slots = saveSlots(tenantId, id, req.slotShiftIds());
        ShiftRotationDto after = toDto(r, slots, shifts);
        auditService.record(tenantId, "ShiftRotation", id, "Update", before, after);
        events.publishEvent(new ShiftScheduleChangedEvent(tenantId, ShiftEnums.ShiftAssignmentLevel.Company, null, null, null));
        return Result.success(after);
    }

    private Result<Void> validateSlots(UUID tenantId, List<UUID> slotShiftIds) {
        Map<UUID, Shift> shifts = shifts(tenantId);
        boolean unknown = slotShiftIds.stream().filter(Objects::nonNull)
            .anyMatch(id -> !shifts.containsKey(id) || !shifts.get(id).isActive());
        if (unknown) {
            return Result.failure(DomainError.validation("SHF-029", "Every rotation slot must reference an active shift or be a rest day."));
        }
        if (slotShiftIds.stream().allMatch(Objects::isNull)) {
            return Result.failure(DomainError.validation("SHF-029", "A rotation needs at least one working slot."));
        }
        return Result.ok();
    }

    private List<ShiftRotationSlot> saveSlots(UUID tenantId, UUID rotationId, List<UUID> slotShiftIds) {
        List<ShiftRotationSlot> slots = new ArrayList<>();
        for (int i = 0; i < slotShiftIds.size(); i++) {
            ShiftRotationSlot slot = new ShiftRotationSlot();
            slot.setTenantId(tenantId);
            slot.setRotationId(rotationId);
            slot.setSlotIndex(i);
            slot.setShiftId(slotShiftIds.get(i));
            slots.add(slot);
        }
        return slotRepository.saveAll(slots);
    }

    private static void apply(ShiftRotation r, SaveShiftRotationRequest req, String code) {
        r.setCode(code);
        r.setName(req.name().trim());
        r.setAnchorDate(req.anchorDate());
        r.setActive(req.isActive());
    }

    private Map<UUID, Shift> shifts(UUID tenantId) {
        return shiftRepository.findAllByTenantIdOrderByStartTimeAsc(tenantId).stream().collect(Collectors.toMap(Shift::getId, s -> s));
    }

    private static ShiftRotationDto toDto(ShiftRotation r, List<ShiftRotationSlot> slots, Map<UUID, Shift> shifts) {
        List<ShiftRotationSlotDto> slotDtos = slots.stream()
            .map(s -> {
                Shift shift = s.getShiftId() != null ? shifts.get(s.getShiftId()) : null;
                return new ShiftRotationSlotDto(s.getSlotIndex(), s.getShiftId(),
                    shift != null ? shift.getCode() : null, shift != null ? shift.getName() : null);
            })
            .toList();
        return new ShiftRotationDto(r.getId(), r.getCode(), r.getName(), r.getAnchorDate(), r.isActive(), slotDtos);
    }
}
