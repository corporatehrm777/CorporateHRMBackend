package com.hrm.api.attendance.service;

import com.hrm.api.attendance.domain.AttendanceDetail;
import com.hrm.api.attendance.domain.AttendanceRecord;
import com.hrm.api.attendance.domain.AttendanceRegularizationRequest;
import com.hrm.api.attendance.domain.RawPunchLog;
import com.hrm.api.attendance.dto.AttendanceDtos.AttendanceDetailDto;
import com.hrm.api.attendance.dto.AttendanceDtos.AttendanceRecordDto;
import com.hrm.api.attendance.dto.AttendanceDtos.RawPunchLogDto;
import com.hrm.api.attendance.dto.AttendanceDtos.RegularizationRequestDto;
import com.hrm.api.employees.dto.EmployeeDtos.EmployeeSummary;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Entity-to-DTO mapping shared by every attendance service (single source of truth). */
final class AttendanceMapper {

    private AttendanceMapper() {}

    static AttendanceRecordDto toRecordDto(AttendanceRecord r, EmployeeSummary e, Map<UUID, String> deptNames,
                                           Map<UUID, String> branchNames, List<AttendanceDetail> details) {
        List<AttendanceDetailDto> intervals = details.stream()
            .sorted(Comparator.comparingInt(AttendanceDetail::getSequenceOrder))
            .map(d -> new AttendanceDetailDto(d.getId(), d.getSequenceOrder(), d.getIntervalType(), d.getStartUtc(), d.getEndUtc(),
                d.getDurationMinutes(), d.getNotes()))
            .toList();
        return new AttendanceRecordDto(r.getId(), r.getEmployeeId(),
            e != null ? e.employeeCode() : "", e != null ? e.fullName() : "",
            e != null ? deptNames.getOrDefault(e.departmentId(), "") : "",
            e != null ? branchNames.getOrDefault(e.branchId(), "") : "",
            r.getAttendanceDate(), r.getShiftId(), r.getShiftNameSnapshot(), r.getFirstPunchInUtc(), r.getLastPunchOutUtc(),
            r.getGrossMinutes(), r.getBreakMinutes(), r.getNetWorkingMinutes(), r.getLateMinutes(), r.getEarlyDepartureMinutes(),
            r.getOvertimeMinutes(), r.getStatus(), r.isLateArrival(), r.isEarlyDeparture(), r.isHasMissingPunch(), r.isHasInvalidSequence(),
            r.isHasConfigurationException(), r.getExceptionNotes(), r.isFinalized(), intervals);
    }

    static RegularizationRequestDto toRegularizationDto(AttendanceRegularizationRequest r, EmployeeSummary e) {
        return new RegularizationRequestDto(r.getId(), r.getEmployeeId(), e != null ? e.employeeCode() : "", e != null ? e.fullName() : "",
            r.getAttendanceRecordId(), r.getAttendanceDate(), r.getExistingFirstInUtc(), r.getExistingLastOutUtc(),
            r.getRequestedInUtc(), r.getRequestedOutUtc(), r.getRequestedStatus(), r.getReason(), r.getSupportingDocumentName(),
            r.getStatus(), r.getManagerReviewerId(), r.getManagerReviewedAtUtc(), r.getHrReviewerId(), r.getHrReviewedAtUtc(),
            r.getReviewerComment(), r.getCreatedAtUtc());
    }

    static RawPunchLogDto toPunchDto(RawPunchLog p, String employeeName) {
        return new RawPunchLogDto(p.getId(), p.getEmployeeId(), employeeName, p.getBiometricEmployeeCode(), p.getBiometricMachineId(),
            p.getPunchTimestampUtc(), p.getPunchLocalTime(), p.getEventType(), p.getSource(), p.isValidSequence(), p.getValidationMessage());
    }
}
