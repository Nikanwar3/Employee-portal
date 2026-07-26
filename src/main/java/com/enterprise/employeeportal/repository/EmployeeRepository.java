package com.enterprise.employeeportal.repository;

import com.enterprise.employeeportal.entity.Employee;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    Optional<Employee> findByEmail(String email);

    boolean existsByEmail(String email);

    java.util.List<Employee> findByDepartmentId(Long departmentId);
}
