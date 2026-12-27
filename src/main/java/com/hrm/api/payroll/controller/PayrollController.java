package com.hrm.api.payroll.controller;

import com.hrm.api.payroll.dto.PayrollDtos.CreatePayrollRunRequest;
import com.hrm.api.payroll.dto.PayrollDtos.DisbursePayrollRunRequest;
import com.hrm.api.payroll.dto.PayrollDtos.EmployeeSalaryDto;
import com.hrm.api.payroll.dto.PayrollDtos.PayrollRunDto;
import com.hrm.api.payroll.dto.PayrollDtos.PayrollSettingsDto;
import com.hrm.api.payroll.dto.PayrollDtos.PayslipDto;
import com.hrm.api.payroll.dto.PayrollDtos.PayslipSummaryDto;
import com.hrm.api.payroll.dto.PayrollDtos.SalaryStructureDto;
import com.hrm.api.payroll.dto.PayrollDtos.SaveEmployeeSalaryRequest;
import com.hrm.api.payroll.dto.PayrollDtos.SaveSalaryStructureRequest;
import com.hrm.api.payroll.dto.PayrollDtos.UpdatePayrollSettingsRequest;
import com.hrm.api.payroll.service.PayrollConfigurationService;
import com.hrm.api.payroll.service.PayrollRunService;
import com.hrm.api.shared.security.PermissionsCatalog.Payroll;
import com.hrm.api.shared.security.RequiresPermission;
import com.hrm.api.shared.web.FileResponses;
import com.hrm.api.shared.web.ResultResponseMapper;
import jakarta.validation.Valid;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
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
@RequestMapping("/api/v1/payroll")
public class PayrollController {

    private final PayrollConfigurationService configuration;
    private final PayrollRunService runs;

    public PayrollController(PayrollConfigurationService configuration, PayrollRunService runs) {
        this.configuration = configuration;
        this.runs = runs;
    }

    @GetMapping("/settings")
    @RequiresPermission({Payroll.READ, Payroll.MANAGE})
    public PayrollSettingsDto getSettings() {
        return configuration.getSettings();
    }

    @PutMapping("/settings")
    @RequiresPermission(Payroll.MANAGE)
    public ResponseEntity<PayrollSettingsDto> updateSettings(@Valid @RequestBody UpdatePayrollSettingsRequest req) {
        return ResultResponseMapper.toResponse(configuration.updateSettings(req));
    }

    @GetMapping("/structures")
    @RequiresPermission({Payroll.READ, Payroll.MANAGE})
    public List<SalaryStructureDto> getStructures() {
        return configuration.getStructures();
    }

    @PostMapping("/structures")
    @RequiresPermission(Payroll.MANAGE)
    public ResponseEntity<SalaryStructureDto> createStructure(@Valid @RequestBody SaveSalaryStructureRequest req) {
        return ResultResponseMapper.toCreated(configuration.createStructure(req), s -> "/api/v1/payroll/structures/" + s.id());
    }

    @PutMapping("/structures/{id}")
    @RequiresPermission(Payroll.MANAGE)
    public ResponseEntity<SalaryStructureDto> updateStructure(@PathVariable UUID id, @Valid @RequestBody SaveSalaryStructureRequest req) {
        return ResultResponseMapper.toResponse(configuration.updateStructure(id, req));
    }

    @GetMapping("/salaries")
    @RequiresPermission({Payroll.READ, Payroll.MANAGE})
    public List<EmployeeSalaryDto> getSalaries(@RequestParam(required = false) UUID employeeId) {
        return configuration.getSalaries(employeeId);
    }

    @PostMapping("/salaries")
    @RequiresPermission(Payroll.MANAGE)
    public ResponseEntity<EmployeeSalaryDto> addSalary(@Valid @RequestBody SaveEmployeeSalaryRequest req) {
        return ResultResponseMapper.toCreated(configuration.addSalary(req), s -> "/api/v1/payroll/salaries/" + s.id());
    }

    @DeleteMapping("/salaries/{id}")
    @RequiresPermission(Payroll.MANAGE)
    public ResponseEntity<Void> deleteSalary(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(configuration.deleteSalary(id));
    }

    @GetMapping("/runs")
    @RequiresPermission({Payroll.READ, Payroll.MANAGE})
    public List<PayrollRunDto> getRuns() {
        return runs.getRuns();
    }

    @PostMapping("/runs")
    @RequiresPermission(Payroll.MANAGE)
    public ResponseEntity<PayrollRunDto> createRun(@Valid @RequestBody CreatePayrollRunRequest req) {
        return ResultResponseMapper.toCreated(runs.createRun(req), r -> "/api/v1/payroll/runs/" + r.id());
    }

    @PostMapping("/runs/{id}/calculate")
    @RequiresPermission(Payroll.MANAGE)
    public ResponseEntity<PayrollRunDto> calculate(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(runs.calculate(id));
    }

    @PostMapping("/runs/{id}/approve")
    @RequiresPermission(Payroll.APPROVE)
    public ResponseEntity<PayrollRunDto> approve(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(runs.approve(id));
    }

    @PostMapping("/runs/{id}/disburse")
    @RequiresPermission(Payroll.APPROVE)
    public ResponseEntity<PayrollRunDto> disburse(@PathVariable UUID id, @Valid @RequestBody DisbursePayrollRunRequest req) {
        return ResultResponseMapper.toResponse(runs.disburse(id, req));
    }

    @DeleteMapping("/runs/{id}")
    @RequiresPermission(Payroll.MANAGE)
    public ResponseEntity<Void> deleteRun(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(runs.deleteRun(id));
    }

    @GetMapping("/runs/{id}/payslips")
    @RequiresPermission({Payroll.READ, Payroll.MANAGE})
    public ResponseEntity<List<PayslipSummaryDto>> getRunPayslips(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(runs.getRunPayslips(id));
    }

    @GetMapping("/runs/{id}/export")
    @RequiresPermission(Payroll.READ)
    public ResponseEntity<Resource> exportRun(@PathVariable UUID id) {
        String csv = runs.exportRun(id).orElseThrow();
        return FileResponses.attachment("payroll-" + id + ".csv", "text/csv", new ByteArrayResource(csv.getBytes(StandardCharsets.UTF_8)));
    }

    @GetMapping("/payslips/mine")
    @RequiresPermission(Payroll.READ_OWN)
    public List<PayslipSummaryDto> getMyPayslips() {
        return runs.getMyPayslips();
    }

    @GetMapping("/payslips/{id}")
    @RequiresPermission({Payroll.READ_OWN, Payroll.READ})
    public ResponseEntity<PayslipDto> getPayslip(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(runs.getPayslip(id));
    }
}
