package com.enterprise.employeeportal.security;

import com.enterprise.employeeportal.entity.Employee;
import com.enterprise.employeeportal.entity.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private JwtService jwtService;
    private Employee employee;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(
                "unit-test-secret-key-must-be-long-enough-for-hmac-sha-256-0123456789",
                3600000L);
        employee = Employee.builder()
                .firstName("Jane")
                .lastName("Doe")
                .email("jane.doe@example.com")
                .password("encoded")
                .role(Role.EMPLOYEE)
                .build();
        employee.setId(1L);
    }

    @Test
    void generatesTokenContainingEmployeeEmailAsSubject() {
        String token = jwtService.generateToken(employee);

        assertThat(token).isNotBlank();
        assertThat(jwtService.extractUsername(token)).isEqualTo(employee.getEmail());
    }

    @Test
    void tokenIsValidForMatchingUser() {
        String token = jwtService.generateToken(employee);

        assertThat(jwtService.isTokenValid(token, employee)).isTrue();
    }

    @Test
    void tokenIsInvalidForDifferentUser() {
        String token = jwtService.generateToken(employee);
        Employee otherEmployee = Employee.builder()
                .email("other@example.com")
                .role(Role.EMPLOYEE)
                .build();
        otherEmployee.setId(2L);

        assertThat(jwtService.isTokenValid(token, otherEmployee)).isFalse();
    }
}
