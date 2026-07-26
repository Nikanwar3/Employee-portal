package com.enterprise.employeeportal.dto.payroll;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PayrollResponse {

    private Long id;
    private Long employeeId;
    private String employeeName;
    private int month;
    private int year;
    private BigDecimal baseSalary;
    private BigDecimal deductions;
    private BigDecimal bonuses;
    private BigDecimal netSalary;
    private int paidLeaveDays;
    private int unpaidLeaveDays;
    private int daysPresent;
}
