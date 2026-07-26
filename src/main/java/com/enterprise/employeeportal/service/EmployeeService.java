package com.enterprise.employeeportal.service;

import com.enterprise.employeeportal.dto.employee.EmployeeRequest;
import com.enterprise.employeeportal.dto.employee.EmployeeResponse;
import com.enterprise.employeeportal.entity.Department;
import com.enterprise.employeeportal.entity.Employee;
import com.enterprise.employeeportal.exception.BadRequestException;
import com.enterprise.employeeportal.exception.DuplicateResourceException;
import com.enterprise.employeeportal.exception.ResourceNotFoundException;
import com.enterprise.employeeportal.repository.DepartmentRepository;
import com.enterprise.employeeportal.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;
    private final EmailService emailService;

    public EmployeeResponse create(EmployeeRequest request) {
        if (employeeRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("An employee already exists with email: " + request.getEmail());
        }
        if (request.getPassword() == null || request.getPassword().isBlank()) {
            throw new BadRequestException("Password is required to create an employee");
        }

        Employee employee = Employee.builder()
                .firstName(request.getFirstName())
                .lastName(request.getLastName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .phoneNumber(request.getPhoneNumber())
                .designation(request.getDesignation())
                .role(request.getRole())
                .department(resolveDepartment(request.getDepartmentId()))
                .dateOfJoining(request.getDateOfJoining())
                .baseSalary(request.getBaseSalary())
                .active(true)
                .annualLeaveBalance(24)
                .build();

        employee = employeeRepository.save(employee);
        auditLogService.log("CREATE", "Employee", employee.getId(), "Created employee " + employee.getEmail());
        emailService.send(employee.getEmail(), "Welcome to the Employee Portal",
                "Hi " + employee.getFirstName() + ", your account has been created.");
        return toResponse(employee);
    }

    @Transactional(readOnly = true)
    public List<EmployeeResponse> getAll() {
        return employeeRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public EmployeeResponse getById(Long id) {
        return toResponse(findEntity(id));
    }

    public EmployeeResponse update(Long id, EmployeeRequest request) {
        Employee employee = findEntity(id);

        if (!employee.getEmail().equalsIgnoreCase(request.getEmail())
                && employeeRepository.existsByEmail(request.getEmail())) {
            throw new DuplicateResourceException("An employee already exists with email: " + request.getEmail());
        }

        employee.setFirstName(request.getFirstName());
        employee.setLastName(request.getLastName());
        employee.setEmail(request.getEmail());
        employee.setPhoneNumber(request.getPhoneNumber());
        employee.setDesignation(request.getDesignation());
        employee.setRole(request.getRole());
        employee.setDepartment(resolveDepartment(request.getDepartmentId()));
        employee.setDateOfJoining(request.getDateOfJoining());
        employee.setBaseSalary(request.getBaseSalary());

        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            employee.setPassword(passwordEncoder.encode(request.getPassword()));
        }

        employee = employeeRepository.save(employee);
        auditLogService.log("UPDATE", "Employee", employee.getId(), "Updated employee " + employee.getEmail());
        return toResponse(employee);
    }

    public void delete(Long id) {
        Employee employee = findEntity(id);
        employee.setActive(false);
        employeeRepository.save(employee);
        auditLogService.log("DEACTIVATE", "Employee", id, "Deactivated employee " + employee.getEmail());
    }

    @Transactional(readOnly = true)
    public Employee findEntity(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public Employee findByEmail(String email) {
        return employeeRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with email: " + email));
    }

    private Department resolveDepartment(Long departmentId) {
        if (departmentId == null) {
            return null;
        }
        return departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + departmentId));
    }

    public EmployeeResponse toResponse(Employee employee) {
        return EmployeeResponse.builder()
                .id(employee.getId())
                .firstName(employee.getFirstName())
                .lastName(employee.getLastName())
                .email(employee.getEmail())
                .phoneNumber(employee.getPhoneNumber())
                .designation(employee.getDesignation())
                .role(employee.getRole())
                .departmentId(employee.getDepartment() != null ? employee.getDepartment().getId() : null)
                .departmentName(employee.getDepartment() != null ? employee.getDepartment().getName() : null)
                .dateOfJoining(employee.getDateOfJoining())
                .baseSalary(employee.getBaseSalary())
                .active(employee.isActive())
                .annualLeaveBalance(employee.getAnnualLeaveBalance())
                .build();
    }
}
