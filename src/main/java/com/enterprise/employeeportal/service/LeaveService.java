package com.enterprise.employeeportal.service;

import com.enterprise.employeeportal.dto.leave.LeaveApprovalDto;
import com.enterprise.employeeportal.dto.leave.LeaveRequestDto;
import com.enterprise.employeeportal.dto.leave.LeaveResponseDto;
import com.enterprise.employeeportal.entity.Employee;
import com.enterprise.employeeportal.entity.LeaveRequest;
import com.enterprise.employeeportal.entity.LeaveStatus;
import com.enterprise.employeeportal.entity.LeaveType;
import com.enterprise.employeeportal.exception.BadRequestException;
import com.enterprise.employeeportal.exception.ResourceNotFoundException;
import com.enterprise.employeeportal.repository.EmployeeRepository;
import com.enterprise.employeeportal.repository.LeaveRequestRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class LeaveService {

    private final LeaveRequestRepository leaveRequestRepository;
    private final EmployeeRepository employeeRepository;
    private final AuditLogService auditLogService;
    private final EmailService emailService;

    public LeaveResponseDto apply(Long employeeId, LeaveRequestDto request) {
        Employee employee = findEmployee(employeeId);

        if (request.getEndDate().isBefore(request.getStartDate())) {
            throw new BadRequestException("End date cannot be before start date");
        }

        List<LeaveRequest> overlapping = leaveRequestRepository.findOverlapping(
                employeeId, request.getStartDate(), request.getEndDate());
        if (!overlapping.isEmpty()) {
            throw new BadRequestException("You already have a leave request overlapping these dates");
        }

        long numberOfDays = request.getEndDate().toEpochDay() - request.getStartDate().toEpochDay() + 1;
        if (request.getLeaveType() != LeaveType.UNPAID && numberOfDays > employee.getAnnualLeaveBalance()) {
            throw new BadRequestException("Insufficient leave balance. Available: " + employee.getAnnualLeaveBalance() + " days");
        }

        LeaveRequest leaveRequest = LeaveRequest.builder()
                .employee(employee)
                .leaveType(request.getLeaveType())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .reason(request.getReason())
                .status(LeaveStatus.PENDING)
                .build();

        leaveRequest = leaveRequestRepository.save(leaveRequest);
        auditLogService.log("APPLY", "LeaveRequest", leaveRequest.getId(),
                "Employee " + employee.getEmail() + " applied for " + numberOfDays + " day(s) of " + request.getLeaveType());

        return toResponse(leaveRequest);
    }

    @Transactional(readOnly = true)
    public List<LeaveResponseDto> getForEmployee(Long employeeId) {
        return leaveRequestRepository.findByEmployeeId(employeeId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<LeaveResponseDto> getPending() {
        return leaveRequestRepository.findByStatus(LeaveStatus.PENDING).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<LeaveResponseDto> getAll() {
        return leaveRequestRepository.findAll().stream().map(this::toResponse).toList();
    }

    public LeaveResponseDto review(Long leaveRequestId, Long reviewerId, LeaveApprovalDto decision) {
        LeaveRequest leaveRequest = leaveRequestRepository.findById(leaveRequestId)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found with id: " + leaveRequestId));

        if (leaveRequest.getStatus() != LeaveStatus.PENDING) {
            throw new BadRequestException("This leave request has already been reviewed");
        }

        Employee reviewer = findEmployee(reviewerId);
        Employee employee = leaveRequest.getEmployee();

        leaveRequest.setReviewedBy(reviewer);
        leaveRequest.setReviewComment(decision.getComment());

        if (decision.isApprove()) {
            leaveRequest.setStatus(LeaveStatus.APPROVED);
            if (leaveRequest.getLeaveType() != LeaveType.UNPAID) {
                int remaining = (int) (employee.getAnnualLeaveBalance() - leaveRequest.getNumberOfDays());
                employee.setAnnualLeaveBalance(Math.max(remaining, 0));
                employeeRepository.save(employee);
            }
        } else {
            leaveRequest.setStatus(LeaveStatus.REJECTED);
        }

        leaveRequest = leaveRequestRepository.save(leaveRequest);
        auditLogService.log(decision.isApprove() ? "APPROVE" : "REJECT", "LeaveRequest", leaveRequest.getId(),
                "Reviewed by " + reviewer.getEmail());

        emailService.send(employee.getEmail(), "Leave request " + leaveRequest.getStatus().name().toLowerCase(),
                "Your leave request from " + leaveRequest.getStartDate() + " to " + leaveRequest.getEndDate()
                        + " has been " + leaveRequest.getStatus().name().toLowerCase() + ".");

        return toResponse(leaveRequest);
    }

    public LeaveResponseDto cancel(Long leaveRequestId, Long employeeId) {
        LeaveRequest leaveRequest = leaveRequestRepository.findById(leaveRequestId)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found with id: " + leaveRequestId));

        if (!leaveRequest.getEmployee().getId().equals(employeeId)) {
            throw new BadRequestException("You can only cancel your own leave requests");
        }
        if (leaveRequest.getStatus() == LeaveStatus.CANCELLED) {
            throw new BadRequestException("This leave request is already cancelled");
        }

        if (leaveRequest.getStatus() == LeaveStatus.APPROVED && leaveRequest.getLeaveType() != LeaveType.UNPAID) {
            Employee employee = leaveRequest.getEmployee();
            employee.setAnnualLeaveBalance(employee.getAnnualLeaveBalance() + (int) leaveRequest.getNumberOfDays());
            employeeRepository.save(employee);
        }

        leaveRequest.setStatus(LeaveStatus.CANCELLED);
        leaveRequest = leaveRequestRepository.save(leaveRequest);
        auditLogService.log("CANCEL", "LeaveRequest", leaveRequest.getId(), "Cancelled by employee " + employeeId);

        return toResponse(leaveRequest);
    }

    private Employee findEmployee(Long employeeId) {
        return employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with id: " + employeeId));
    }

    private LeaveResponseDto toResponse(LeaveRequest leaveRequest) {
        return LeaveResponseDto.builder()
                .id(leaveRequest.getId())
                .employeeId(leaveRequest.getEmployee().getId())
                .employeeName(leaveRequest.getEmployee().getFirstName() + " " + leaveRequest.getEmployee().getLastName())
                .leaveType(leaveRequest.getLeaveType())
                .startDate(leaveRequest.getStartDate())
                .endDate(leaveRequest.getEndDate())
                .numberOfDays(leaveRequest.getNumberOfDays())
                .reason(leaveRequest.getReason())
                .status(leaveRequest.getStatus())
                .reviewedByName(leaveRequest.getReviewedBy() != null
                        ? leaveRequest.getReviewedBy().getFirstName() + " " + leaveRequest.getReviewedBy().getLastName()
                        : null)
                .reviewComment(leaveRequest.getReviewComment())
                .build();
    }
}
