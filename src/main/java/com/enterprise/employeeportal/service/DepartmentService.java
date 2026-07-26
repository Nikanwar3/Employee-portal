package com.enterprise.employeeportal.service;

import com.enterprise.employeeportal.dto.department.DepartmentRequest;
import com.enterprise.employeeportal.dto.department.DepartmentResponse;
import com.enterprise.employeeportal.entity.Department;
import com.enterprise.employeeportal.exception.DuplicateResourceException;
import com.enterprise.employeeportal.exception.ResourceNotFoundException;
import com.enterprise.employeeportal.repository.DepartmentRepository;
import com.enterprise.employeeportal.repository.EmployeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;
    private final AuditLogService auditLogService;

    public DepartmentResponse create(DepartmentRequest request) {
        if (departmentRepository.existsByName(request.getName())) {
            throw new DuplicateResourceException("Department already exists with name: " + request.getName());
        }
        Department department = Department.builder()
                .name(request.getName())
                .description(request.getDescription())
                .build();
        department = departmentRepository.save(department);
        auditLogService.log("CREATE", "Department", department.getId(), "Created department " + department.getName());
        return toResponse(department);
    }

    @Transactional(readOnly = true)
    public List<DepartmentResponse> getAll() {
        return departmentRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public DepartmentResponse getById(Long id) {
        return toResponse(findEntity(id));
    }

    public DepartmentResponse update(Long id, DepartmentRequest request) {
        Department department = findEntity(id);
        department.setName(request.getName());
        department.setDescription(request.getDescription());
        department = departmentRepository.save(department);
        auditLogService.log("UPDATE", "Department", department.getId(), "Updated department " + department.getName());
        return toResponse(department);
    }

    public void delete(Long id) {
        Department department = findEntity(id);
        departmentRepository.delete(department);
        auditLogService.log("DELETE", "Department", id, "Deleted department " + department.getName());
    }

    private Department findEntity(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with id: " + id));
    }

    private DepartmentResponse toResponse(Department department) {
        long employeeCount = employeeRepository.findByDepartmentId(department.getId()).size();
        return DepartmentResponse.builder()
                .id(department.getId())
                .name(department.getName())
                .description(department.getDescription())
                .employeeCount(employeeCount)
                .build();
    }
}
