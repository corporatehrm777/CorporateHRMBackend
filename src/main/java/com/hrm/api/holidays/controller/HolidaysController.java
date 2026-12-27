package com.hrm.api.holidays.controller;

import com.hrm.api.holidays.dto.HolidayDtos.ApplicableHolidayDto;
import com.hrm.api.holidays.dto.HolidayDtos.HolidayCalendarDto;
import com.hrm.api.holidays.dto.HolidayDtos.HolidayDto;
import com.hrm.api.holidays.dto.HolidayDtos.OptionalHolidayAllowanceDto;
import com.hrm.api.holidays.dto.HolidayDtos.SaveHolidayCalendarRequest;
import com.hrm.api.holidays.dto.HolidayDtos.SaveHolidayRequest;
import com.hrm.api.holidays.service.HolidayService;
import com.hrm.api.shared.security.PermissionsCatalog.Holidays;
import com.hrm.api.shared.security.RequiresPermission;
import com.hrm.api.shared.tenancy.TenantContext;
import com.hrm.api.shared.time.TenantClock;
import com.hrm.api.shared.web.ResultResponseMapper;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/holidays")
public class HolidaysController {

    private final HolidayService holidayService;
    private final TenantClock clock;

    public HolidaysController(HolidayService holidayService, TenantClock clock) {
        this.holidayService = holidayService;
        this.clock = clock;
    }

    @GetMapping("/calendars")
    @RequiresPermission(Holidays.READ)
    public List<HolidayCalendarDto> getCalendars(@RequestParam(required = false) Integer year) {
        return holidayService.getCalendars(year);
    }

    @PostMapping("/calendars")
    @RequiresPermission(Holidays.MANAGE)
    public ResponseEntity<HolidayCalendarDto> createCalendar(@Valid @RequestBody SaveHolidayCalendarRequest req) {
        return ResultResponseMapper.toCreated(holidayService.createCalendar(req), c -> "/api/v1/holidays/calendars/" + c.id());
    }

    @PutMapping("/calendars/{id}")
    @RequiresPermission(Holidays.MANAGE)
    public ResponseEntity<HolidayCalendarDto> updateCalendar(@PathVariable UUID id, @Valid @RequestBody SaveHolidayCalendarRequest req) {
        return ResultResponseMapper.toResponse(holidayService.updateCalendar(id, req));
    }

    @PostMapping
    @RequiresPermission(Holidays.MANAGE)
    public ResponseEntity<HolidayDto> addHoliday(@Valid @RequestBody SaveHolidayRequest req) {
        return ResultResponseMapper.toCreated(holidayService.addHoliday(req), h -> "/api/v1/holidays/" + h.id());
    }

    @PutMapping("/{id}")
    @RequiresPermission(Holidays.MANAGE)
    public ResponseEntity<HolidayDto> updateHoliday(@PathVariable UUID id, @Valid @RequestBody SaveHolidayRequest req) {
        return ResultResponseMapper.toResponse(holidayService.updateHoliday(id, req));
    }

    @DeleteMapping("/{id}")
    @RequiresPermission(Holidays.MANAGE)
    public ResponseEntity<Void> deleteHoliday(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(holidayService.deleteHoliday(id));
    }

    @GetMapping("/applicable")
    @RequiresPermission(Holidays.READ)
    public List<ApplicableHolidayDto> getApplicable(@RequestParam(required = false) Integer year) {
        return holidayService.getApplicableHolidaysForCurrentUser(year != null ? year : currentYear());
    }

    @GetMapping("/optional-allowance")
    @RequiresPermission(Holidays.READ)
    public ResponseEntity<OptionalHolidayAllowanceDto> getOptionalAllowance(@RequestParam(required = false) Integer year) {
        return ResultResponseMapper.toResponse(holidayService.getOptionalAllowance(year != null ? year : currentYear()));
    }

    @PostMapping("/{holidayId}/select-optional")
    @RequiresPermission(Holidays.READ)
    public ResponseEntity<Void> selectOptional(@PathVariable UUID holidayId) {
        return ResultResponseMapper.toResponse(holidayService.selectOptionalHoliday(holidayId));
    }

    @DeleteMapping("/{holidayId}/select-optional")
    @RequiresPermission(Holidays.READ)
    public ResponseEntity<Void> deselectOptional(@PathVariable UUID holidayId) {
        return ResultResponseMapper.toResponse(holidayService.deselectOptionalHoliday(holidayId));
    }

    private int currentYear() {
        return clock.today(TenantContext.requireTenantId()).getYear();
    }
}
