package com.enterprise.employeeportal.repository;

import com.enterprise.employeeportal.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
}
