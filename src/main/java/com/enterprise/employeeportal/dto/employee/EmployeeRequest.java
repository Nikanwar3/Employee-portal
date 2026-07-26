package com.enterprise.employeeportal.dto.employee;

import com.enterprise.employeeportal.entity.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeRequest {

    @NotBlank
    private String firstName;

    @NotBlank
    private String lastName;

    @NotBlank
    @Email
    private String email;

    private String password;

    private String phoneNumber;

    private String designation;

    @NotNull
    private Role role;

    private Long departmentId;

    private LocalDate dateOfJoining;

    private BigDecimal baseSalary;
}
