package com.enterprise.employeeportal.controller;

import com.enterprise.employeeportal.dto.common.ApiResponse;
import com.enterprise.employeeportal.dto.payroll.PayrollGenerateRequest;
import com.enterprise.employeeportal.dto.payroll.PayrollResponse;
import com.enterprise.employeeportal.entity.Employee;
import com.enterprise.employeeportal.service.PayrollService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/payroll")
@RequiredArgsConstructor
@Tag(name = "Payroll")
public class PayrollController {

    private final PayrollService payrollService;

    @PostMapping("/generate")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public ResponseEntity<ApiResponse<PayrollResponse>> generate(@Valid @RequestBody PayrollGenerateRequest request) {
        return ResponseEntity.ok(ApiResponse.success("Payroll generated", payrollService.generate(request)));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<List<PayrollResponse>>> myPayroll(@AuthenticationPrincipal Employee employee) {
        return ResponseEntity.ok(ApiResponse.success(payrollService.getForEmployee(employee.getId())));
    }

    @GetMapping("/employee/{employeeId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public ResponseEntity<ApiResponse<List<PayrollResponse>>> forEmployee(@PathVariable Long employeeId) {
        return ResponseEntity.ok(ApiResponse.success(payrollService.getForEmployee(employeeId)));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public ResponseEntity<ApiResponse<List<PayrollResponse>>> forMonth(@RequestParam int month, @RequestParam int year) {
        return ResponseEntity.ok(ApiResponse.success(payrollService.getForMonth(month, year)));
    }
}
