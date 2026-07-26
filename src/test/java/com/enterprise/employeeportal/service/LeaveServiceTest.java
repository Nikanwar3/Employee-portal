package com.enterprise.employeeportal.service;

import com.enterprise.employeeportal.dto.leave.LeaveApprovalDto;
import com.enterprise.employeeportal.dto.leave.LeaveRequestDto;
import com.enterprise.employeeportal.dto.leave.LeaveResponseDto;
import com.enterprise.employeeportal.entity.Employee;
import com.enterprise.employeeportal.entity.LeaveRequest;
import com.enterprise.employeeportal.entity.LeaveStatus;
import com.enterprise.employeeportal.entity.LeaveType;
import com.enterprise.employeeportal.entity.Role;
import com.enterprise.employeeportal.exception.BadRequestException;
import com.enterprise.employeeportal.repository.EmployeeRepository;
import com.enterprise.employeeportal.repository.LeaveRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LeaveServiceTest {

    @Mock
    private LeaveRequestRepository leaveRequestRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private LeaveService leaveService;

    private Employee employee;

    @BeforeEach
    void setUp() {
        employee = Employee.builder()
                .email("emp@example.com")
                .firstName("Emp")
                .lastName("Loyee")
                .role(Role.EMPLOYEE)
                .annualLeaveBalance(10)
                .build();
        employee.setId(1L);
    }

    @Test
    void appliesForLeaveWhenBalanceIsSufficient() {
        LeaveRequestDto request = new LeaveRequestDto(
                LeaveType.CASUAL, LocalDate.now().plusDays(1), LocalDate.now().plusDays(2), "vacation");

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(leaveRequestRepository.findOverlapping(anyLong(), any(), any())).thenReturn(List.of());
        when(leaveRequestRepository.save(any(LeaveRequest.class))).thenAnswer(invocation -> {
            LeaveRequest leaveRequest = invocation.getArgument(0);
            leaveRequest.setId(100L);
            return leaveRequest;
        });

        LeaveResponseDto response = leaveService.apply(1L, request);

        assertThat(response.getId()).isEqualTo(100L);
        assertThat(response.getStatus()).isEqualTo(LeaveStatus.PENDING);
        assertThat(response.getNumberOfDays()).isEqualTo(2);
    }

    @Test
    void rejectsLeaveWhenBalanceIsInsufficient() {
        employee.setAnnualLeaveBalance(1);
        LeaveRequestDto request = new LeaveRequestDto(
                LeaveType.CASUAL, LocalDate.now().plusDays(1), LocalDate.now().plusDays(5), "vacation");

        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(leaveRequestRepository.findOverlapping(anyLong(), any(), any())).thenReturn(List.of());

        assertThatThrownBy(() -> leaveService.apply(1L, request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Insufficient leave balance");
    }

    @Test
    void approvingLeaveDeductsBalance() {
        LeaveRequest leaveRequest = LeaveRequest.builder()
                .employee(employee)
                .leaveType(LeaveType.CASUAL)
                .startDate(LocalDate.now())
                .endDate(LocalDate.now().plusDays(2))
                .status(LeaveStatus.PENDING)
                .build();
        leaveRequest.setId(50L);

        when(leaveRequestRepository.findById(50L)).thenReturn(Optional.of(leaveRequest));
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(leaveRequestRepository.save(any(LeaveRequest.class))).thenAnswer(invocation -> invocation.getArgument(0));

        LeaveApprovalDto decision = new LeaveApprovalDto(true, "approved");
        LeaveResponseDto response = leaveService.review(50L, 1L, decision);

        assertThat(response.getStatus()).isEqualTo(LeaveStatus.APPROVED);
        assertThat(employee.getAnnualLeaveBalance()).isEqualTo(7);
    }
}
