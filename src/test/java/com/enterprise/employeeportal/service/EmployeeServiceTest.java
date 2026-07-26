package com.enterprise.employeeportal.service;

import com.enterprise.employeeportal.dto.employee.EmployeeRequest;
import com.enterprise.employeeportal.dto.employee.EmployeeResponse;
import com.enterprise.employeeportal.entity.Employee;
import com.enterprise.employeeportal.entity.Role;
import com.enterprise.employeeportal.exception.BadRequestException;
import com.enterprise.employeeportal.exception.DuplicateResourceException;
import com.enterprise.employeeportal.repository.DepartmentRepository;
import com.enterprise.employeeportal.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private EmployeeService employeeService;

    private EmployeeRequest request;

    @BeforeEach
    void setUp() {
        request = new EmployeeRequest();
        request.setFirstName("John");
        request.setLastName("Smith");
        request.setEmail("john.smith@example.com");
        request.setPassword("Secret123");
        request.setRole(Role.EMPLOYEE);
    }

    @Test
    void createsEmployeeWhenEmailIsUnique() {
        when(employeeRepository.existsByEmail(request.getEmail())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded-password");
        when(employeeRepository.save(any(Employee.class))).thenAnswer(invocation -> {
            Employee employee = invocation.getArgument(0);
            employee.setId(10L);
            return employee;
        });

        EmployeeResponse response = employeeService.create(request);

        assertThat(response.getId()).isEqualTo(10L);
        assertThat(response.getEmail()).isEqualTo(request.getEmail());
        assertThat(response.isActive()).isTrue();
        verify(auditLogService).log("CREATE", "Employee", 10L, "Created employee " + request.getEmail());
    }

    @Test
    void rejectsDuplicateEmail() {
        when(employeeRepository.existsByEmail(request.getEmail())).thenReturn(true);

        assertThatThrownBy(() -> employeeService.create(request))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void rejectsMissingPassword() {
        request.setPassword(" ");
        when(employeeRepository.existsByEmail(request.getEmail())).thenReturn(false);

        assertThatThrownBy(() -> employeeService.create(request))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void deactivatesEmployeeInsteadOfHardDeleting() {
        Employee existing = Employee.builder().email("a@b.com").active(true).role(Role.EMPLOYEE).build();
        existing.setId(5L);
        when(employeeRepository.findById(5L)).thenReturn(Optional.of(existing));
        when(employeeRepository.save(any(Employee.class))).thenAnswer(invocation -> invocation.getArgument(0));

        employeeService.delete(5L);

        assertThat(existing.isActive()).isFalse();
        verify(employeeRepository).save(existing);
    }
}
