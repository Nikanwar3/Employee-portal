package com.enterprise.employeeportal.service;

import com.enterprise.employeeportal.dto.payroll.PayrollGenerateRequest;
import com.enterprise.employeeportal.dto.payroll.PayrollResponse;
import com.enterprise.employeeportal.entity.Attendance;
import com.enterprise.employeeportal.entity.Employee;
import com.enterprise.employeeportal.entity.LeaveRequest;
import com.enterprise.employeeportal.entity.LeaveStatus;
import com.enterprise.employeeportal.entity.LeaveType;
import com.enterprise.employeeportal.entity.Payroll;
import com.enterprise.employeeportal.exception.BadRequestException;
import com.enterprise.employeeportal.exception.ResourceNotFoundException;
import com.enterprise.employeeportal.repository.AttendanceRepository;
import com.enterprise.employeeportal.repository.EmployeeRepository;
import com.enterprise.employeeportal.repository.LeaveRequestRepository;
import com.enterprise.employeeportal.repository.PayrollRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class PayrollService {

    private final PayrollRepository payrollRepository;
    private final EmployeeRepository employeeRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final AuditLogService auditLogService;
    private final EmailService emailService;

    public PayrollResponse generate(PayrollGenerateRequest request) {
        Employee employee = employeeRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with id: " + request.getEmployeeId()));

        if (payrollRepository.findByEmployeeIdAndMonthAndYear(employee.getId(), request.getMonth(), request.getYear()).isPresent()) {
            throw new BadRequestException("Payroll already generated for this employee for the given month/year");
        }
        if (employee.getBaseSalary() == null) {
            throw new BadRequestException("Employee does not have a base salary configured");
        }

        YearMonth yearMonth = YearMonth.of(request.getYear(), request.getMonth());
        LocalDate monthStart = yearMonth.atDay(1);
        LocalDate monthEnd = yearMonth.atEndOfMonth();

        List<Attendance> attendanceRecords = attendanceRepository
                .findByEmployeeIdAndDateBetween(employee.getId(), monthStart, monthEnd);
        long daysPresent = attendanceRecords.stream()
                .filter(a -> a.getStatus() == com.enterprise.employeeportal.entity.AttendanceStatus.PRESENT)
                .count();

        List<LeaveRequest> approvedLeaves = leaveRequestRepository.findByEmployeeIdAndStatusAndStartDateBetween(
                employee.getId(), LeaveStatus.APPROVED, monthStart, monthEnd);
        long paidLeaveDays = approvedLeaves.stream()
                .filter(l -> l.getLeaveType() != LeaveType.UNPAID)
                .mapToLong(LeaveRequest::getNumberOfDays)
                .sum();
        long unpaidLeaveDays = approvedLeaves.stream()
                .filter(l -> l.getLeaveType() == LeaveType.UNPAID)
                .mapToLong(LeaveRequest::getNumberOfDays)
                .sum();

        BigDecimal baseSalary = employee.getBaseSalary();
        BigDecimal bonuses = request.getBonuses() != null ? request.getBonuses() : BigDecimal.ZERO;
        BigDecimal deductions = request.getDeductions() != null ? request.getDeductions() : BigDecimal.ZERO;

        BigDecimal perDaySalary = baseSalary.divide(BigDecimal.valueOf(yearMonth.lengthOfMonth()), 2, RoundingMode.HALF_UP);
        BigDecimal unpaidDeduction = perDaySalary.multiply(BigDecimal.valueOf(unpaidLeaveDays));

        BigDecimal netSalary = baseSalary.add(bonuses).subtract(deductions).subtract(unpaidDeduction);

        Payroll payroll = Payroll.builder()
                .employee(employee)
                .month(request.getMonth())
                .year(request.getYear())
                .baseSalary(baseSalary)
                .bonuses(bonuses)
                .deductions(deductions.add(unpaidDeduction))
                .netSalary(netSalary)
                .paidLeaveDays((int) paidLeaveDays)
                .unpaidLeaveDays((int) unpaidLeaveDays)
                .daysPresent((int) daysPresent)
                .build();

        payroll = payrollRepository.save(payroll);
        auditLogService.log("GENERATE", "Payroll", payroll.getId(),
                "Generated payroll for " + employee.getEmail() + " for " + request.getMonth() + "/" + request.getYear());
        emailService.send(employee.getEmail(), "Payslip generated",
                "Your payslip for " + yearMonth + " has been generated. Net salary: " + netSalary);

        return toResponse(payroll);
    }

    @Transactional(readOnly = true)
    public List<PayrollResponse> getForEmployee(Long employeeId) {
        return payrollRepository.findByEmployeeId(employeeId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<PayrollResponse> getForMonth(int month, int year) {
        return payrollRepository.findByMonthAndYear(month, year).stream().map(this::toResponse).toList();
    }

    private PayrollResponse toResponse(Payroll payroll) {
        return PayrollResponse.builder()
                .id(payroll.getId())
                .employeeId(payroll.getEmployee().getId())
                .employeeName(payroll.getEmployee().getFirstName() + " " + payroll.getEmployee().getLastName())
                .month(payroll.getMonth())
                .year(payroll.getYear())
                .baseSalary(payroll.getBaseSalary())
                .deductions(payroll.getDeductions())
                .bonuses(payroll.getBonuses())
                .netSalary(payroll.getNetSalary())
                .paidLeaveDays(payroll.getPaidLeaveDays())
                .unpaidLeaveDays(payroll.getUnpaidLeaveDays())
                .daysPresent(payroll.getDaysPresent())
                .build();
    }
}
