package com.enterprise.employeeportal.service;

import com.enterprise.employeeportal.dto.attendance.AttendanceMarkRequest;
import com.enterprise.employeeportal.dto.attendance.AttendanceResponse;
import com.enterprise.employeeportal.entity.Attendance;
import com.enterprise.employeeportal.entity.AttendanceStatus;
import com.enterprise.employeeportal.entity.Employee;
import com.enterprise.employeeportal.exception.BadRequestException;
import com.enterprise.employeeportal.exception.ResourceNotFoundException;
import com.enterprise.employeeportal.repository.AttendanceRepository;
import com.enterprise.employeeportal.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final EmployeeRepository employeeRepository;
    private final AuditLogService auditLogService;

    public AttendanceResponse checkIn(Long employeeId) {
        Employee employee = findEmployee(employeeId);
        LocalDate today = LocalDate.now();

        Attendance attendance = attendanceRepository.findByEmployeeIdAndDate(employeeId, today)
                .orElse(null);

        if (attendance != null && attendance.getCheckInTime() != null) {
            throw new BadRequestException("You have already checked in today");
        }

        if (attendance == null) {
            attendance = Attendance.builder()
                    .employee(employee)
                    .date(today)
                    .status(AttendanceStatus.PRESENT)
                    .build();
        }
        attendance.setCheckInTime(LocalTime.now());
        attendance.setStatus(AttendanceStatus.PRESENT);

        attendance = attendanceRepository.save(attendance);
        auditLogService.log("CHECK_IN", "Attendance", attendance.getId(), employee.getEmail() + " checked in");
        return toResponse(attendance);
    }

    public AttendanceResponse checkOut(Long employeeId) {
        LocalDate today = LocalDate.now();
        Attendance attendance = attendanceRepository.findByEmployeeIdAndDate(employeeId, today)
                .orElseThrow(() -> new BadRequestException("You have not checked in today"));

        if (attendance.getCheckOutTime() != null) {
            throw new BadRequestException("You have already checked out today");
        }

        attendance.setCheckOutTime(LocalTime.now());
        attendance = attendanceRepository.save(attendance);
        auditLogService.log("CHECK_OUT", "Attendance", attendance.getId(), "Employee id " + employeeId + " checked out");
        return toResponse(attendance);
    }

    public AttendanceResponse mark(AttendanceMarkRequest request) {
        Employee employee = findEmployee(request.getEmployeeId());

        Attendance attendance = attendanceRepository
                .findByEmployeeIdAndDate(request.getEmployeeId(), request.getDate())
                .orElse(Attendance.builder().employee(employee).date(request.getDate()).build());

        attendance.setStatus(request.getStatus());
        attendance = attendanceRepository.save(attendance);
        auditLogService.log("MARK_ATTENDANCE", "Attendance", attendance.getId(),
                "Marked " + request.getStatus() + " for " + employee.getEmail() + " on " + request.getDate());
        return toResponse(attendance);
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> getForEmployee(Long employeeId, LocalDate from, LocalDate to) {
        return attendanceRepository.findByEmployeeIdAndDateBetween(employeeId, from, to)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> getForDate(LocalDate date) {
        return attendanceRepository.findByDate(date).stream().map(this::toResponse).toList();
    }

    private Employee findEmployee(Long employeeId) {
        return employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with id: " + employeeId));
    }

    private AttendanceResponse toResponse(Attendance attendance) {
        return AttendanceResponse.builder()
                .id(attendance.getId())
                .employeeId(attendance.getEmployee().getId())
                .employeeName(attendance.getEmployee().getFirstName() + " " + attendance.getEmployee().getLastName())
                .date(attendance.getDate())
                .checkInTime(attendance.getCheckInTime())
                .checkOutTime(attendance.getCheckOutTime())
                .status(attendance.getStatus())
                .build();
    }
}
