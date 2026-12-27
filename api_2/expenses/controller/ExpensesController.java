package com.hrm.api.expenses.controller;

import com.hrm.api.expenses.dto.ExpenseDtos.DecideExpenseClaimRequest;
import com.hrm.api.expenses.dto.ExpenseDtos.ExpenseCategoryDto;
import com.hrm.api.expenses.dto.ExpenseDtos.ExpenseClaimDto;
import com.hrm.api.expenses.dto.ExpenseDtos.ReimburseExpenseClaimRequest;
import com.hrm.api.expenses.dto.ExpenseDtos.SaveExpenseCategoryRequest;
import com.hrm.api.expenses.dto.ExpenseDtos.SaveExpenseClaimRequest;
import com.hrm.api.expenses.service.ExpenseService;
import com.hrm.api.shared.security.PermissionsCatalog.Expenses;
import com.hrm.api.shared.security.RequiresPermission;
import com.hrm.api.shared.storage.StoredFiles;
import com.hrm.api.shared.web.FileResponses;
import com.hrm.api.shared.web.ResultResponseMapper;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1/expenses")
public class ExpensesController {

    private final ExpenseService expenses;

    public ExpensesController(ExpenseService expenses) {
        this.expenses = expenses;
    }

    @GetMapping("/categories")
    @RequiresPermission({Expenses.SUBMIT, Expenses.MANAGE})
    public List<ExpenseCategoryDto> getCategories() {
        return expenses.getCategories();
    }

    @PostMapping("/categories")
    @RequiresPermission(Expenses.MANAGE)
    public ResponseEntity<ExpenseCategoryDto> createCategory(@Valid @RequestBody SaveExpenseCategoryRequest req) {
        return ResultResponseMapper.toCreated(expenses.saveCategory(null, req), c -> "/api/v1/expenses/categories/" + c.id());
    }

    @PutMapping("/categories/{id}")
    @RequiresPermission(Expenses.MANAGE)
    public ResponseEntity<ExpenseCategoryDto> updateCategory(@PathVariable UUID id, @Valid @RequestBody SaveExpenseCategoryRequest req) {
        return ResultResponseMapper.toResponse(expenses.saveCategory(id, req));
    }

    @GetMapping("/claims")
    @RequiresPermission({Expenses.SUBMIT, Expenses.APPROVE_TEAM, Expenses.APPROVE_FINANCE, Expenses.MANAGE})
    public List<ExpenseClaimDto> getClaims() {
        return expenses.getClaims();
    }

    @PostMapping("/claims")
    @RequiresPermission(Expenses.SUBMIT)
    public ResponseEntity<ExpenseClaimDto> createClaim(@Valid @RequestBody SaveExpenseClaimRequest req) {
        return ResultResponseMapper.toCreated(expenses.createClaim(req), c -> "/api/v1/expenses/claims/" + c.id());
    }

    @PutMapping("/claims/{id}")
    @RequiresPermission(Expenses.SUBMIT)
    public ResponseEntity<ExpenseClaimDto> updateClaim(@PathVariable UUID id, @Valid @RequestBody SaveExpenseClaimRequest req) {
        return ResultResponseMapper.toResponse(expenses.updateClaim(id, req));
    }

    @PostMapping(value = "/claims/{id}/items/{itemId}/receipt", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RequiresPermission(Expenses.SUBMIT)
    public ResponseEntity<ExpenseClaimDto> uploadReceipt(@PathVariable UUID id, @PathVariable UUID itemId, @RequestPart("file") MultipartFile file) {
        return ResultResponseMapper.toResponse(expenses.uploadReceipt(id, itemId, file));
    }

    @GetMapping("/claims/{id}/items/{itemId}/receipt")
    @RequiresPermission({Expenses.SUBMIT, Expenses.APPROVE_TEAM, Expenses.APPROVE_FINANCE, Expenses.MANAGE})
    public ResponseEntity<Resource> downloadReceipt(@PathVariable UUID id, @PathVariable UUID itemId) {
        StoredFiles.DownloadedFile file = expenses.downloadReceipt(id, itemId).orElseThrow();
        return FileResponses.attachment(file.fileName(), file.contentType(), file.content());
    }

    @PostMapping("/claims/{id}/submit")
    @RequiresPermission(Expenses.SUBMIT)
    public ResponseEntity<ExpenseClaimDto> submit(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(expenses.submit(id));
    }

    @PostMapping("/claims/{id}/cancel")
    @RequiresPermission(Expenses.SUBMIT)
    public ResponseEntity<ExpenseClaimDto> cancel(@PathVariable UUID id) {
        return ResultResponseMapper.toResponse(expenses.cancel(id));
    }

    @PostMapping("/claims/{id}/decide")
    @RequiresPermission({Expenses.APPROVE_TEAM, Expenses.APPROVE_FINANCE})
    public ResponseEntity<ExpenseClaimDto> decide(@PathVariable UUID id, @Valid @RequestBody DecideExpenseClaimRequest req) {
        return ResultResponseMapper.toResponse(expenses.decide(id, req));
    }

    @PostMapping("/claims/{id}/reimburse")
    @RequiresPermission(Expenses.APPROVE_FINANCE)
    public ResponseEntity<ExpenseClaimDto> reimburse(@PathVariable UUID id, @Valid @RequestBody ReimburseExpenseClaimRequest req) {
        return ResultResponseMapper.toResponse(expenses.reimburse(id, req));
    }
}
