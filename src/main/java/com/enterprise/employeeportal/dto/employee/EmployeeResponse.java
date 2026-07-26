package com.enterprise.employeeportal.dto.employee;

import com.enterprise.employeeportal.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeResponse {

    private Long id;
    private String firstName;
    private String lastName;
    private String email;
    private String phoneNumber;
    private String designation;
    private Role role;
    private Long departmentId;
    private String departmentName;
    private LocalDate dateOfJoining;
    private BigDecimal baseSalary;
    private boolean active;
    private int annualLeaveBalance;
}
