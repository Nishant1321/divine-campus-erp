package com.erp.student.repository;

import com.erp.student.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    List<Student> findByTenantId(String tenantId);
    Optional<Student> findByIdAndTenantId(Long id, String tenantId);
    boolean existsByTenantIdAndStudentCode(String tenantId, String studentCode);
    boolean existsByTenantIdAndStudentCodeAndIdNot(String tenantId, String studentCode, Long id);
}
