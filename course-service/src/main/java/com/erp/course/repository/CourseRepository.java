package com.erp.course.repository;

import com.erp.course.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long> {
    List<Course> findByTenantId(String tenantId);
    Optional<Course> findByIdAndTenantId(Long id, String tenantId);
    boolean existsByTenantIdAndCourseCode(String tenantId, String courseCode);
    boolean existsByTenantIdAndCourseCodeAndIdNot(String tenantId, String courseCode, Long id);
}
