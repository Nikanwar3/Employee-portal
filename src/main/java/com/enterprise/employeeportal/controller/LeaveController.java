package com.enterprise.employeeportal.controller;

import com.enterprise.employeeportal.dto.common.ApiResponse;
import com.enterprise.employeeportal.dto.leave.LeaveApprovalDto;
import com.enterprise.employeeportal.dto.leave.LeaveRequestDto;
import com.enterprise.employeeportal.dto.leave.LeaveResponseDto;
import com.enterprise.employeeportal.entity.Employee;
import com.enterprise.employeeportal.service.LeaveService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/leaves")
@RequiredArgsConstructor
@Tag(name = "Leave Management")
public class LeaveController {

    private final LeaveService leaveService;

    @PostMapping
    public ResponseEntity<ApiResponse<LeaveResponseDto>> apply(@AuthenticationPrincipal Employee employee,
                                                                 @Valid @RequestBody LeaveRequestDto request) {
        return ResponseEntity.ok(ApiResponse.success("Leave request submitted", leaveService.apply(employee.getId(), request)));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<List<LeaveResponseDto>>> myLeaves(@AuthenticationPrincipal Employee employee) {
        return ResponseEntity.ok(ApiResponse.success(leaveService.getForEmployee(employee.getId())));
    }

    @GetMapping("/pending")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public ResponseEntity<ApiResponse<List<LeaveResponseDto>>> pending() {
        return ResponseEntity.ok(ApiResponse.success(leaveService.getPending()));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public ResponseEntity<ApiResponse<List<LeaveResponseDto>>> all() {
        return ResponseEntity.ok(ApiResponse.success(leaveService.getAll()));
    }

    @PostMapping("/{id}/review")
    @PreAuthorize("hasAnyRole('ADMIN', 'HR')")
    public ResponseEntity<ApiResponse<LeaveResponseDto>> review(@PathVariable Long id,
                                                                  @AuthenticationPrincipal Employee reviewer,
                                                                  @Valid @RequestBody LeaveApprovalDto decision) {
        return ResponseEntity.ok(ApiResponse.success("Leave request reviewed", leaveService.review(id, reviewer.getId(), decision)));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<LeaveResponseDto>> cancel(@PathVariable Long id,
                                                                  @AuthenticationPrincipal Employee employee) {
        return ResponseEntity.ok(ApiResponse.success("Leave request cancelled", leaveService.cancel(id, employee.getId())));
    }
}
