package com.enterprise.employeeportal.repository;

import com.enterprise.employeeportal.entity.LeaveRequest;
import com.enterprise.employeeportal.entity.LeaveStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    List<LeaveRequest> findByEmployeeId(Long employeeId);

    List<LeaveRequest> findByStatus(LeaveStatus status);

    @org.springframework.data.jpa.repository.Query("""
            select lr from LeaveRequest lr
            where lr.employee.id = :employeeId
              and lr.status in (com.enterprise.employeeportal.entity.LeaveStatus.PENDING, com.enterprise.employeeportal.entity.LeaveStatus.APPROVED)
              and lr.startDate <= :endDate
              and lr.endDate >= :startDate
            """)
    List<LeaveRequest> findOverlapping(Long employeeId, LocalDate startDate, LocalDate endDate);

    List<LeaveRequest> findByEmployeeIdAndStatusAndStartDateBetween(
            Long employeeId, LeaveStatus status, LocalDate from, LocalDate to);
}
