package com.erp.course.service;

import com.erp.common.exception.Exceptions;
import com.erp.common.security.Role;
import com.erp.common.tenant.TenantContext;
import com.erp.course.dto.CourseRequest;
import com.erp.course.dto.CourseResponse;
import com.erp.course.entity.Course;
import com.erp.course.messaging.CourseEventPublisher;
import com.erp.course.repository.CourseRepository;
import com.erp.common.event.CourseEvent;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CourseService {

    private static final Logger log = LoggerFactory.getLogger(CourseService.class);

    private final CourseRepository courseRepository;
    private final CourseEventPublisher courseEventPublisher;

    @Transactional(readOnly = true)
    public List<CourseResponse> findAll() {
        String tenantId = requireTenant();
        return courseRepository.findByTenantId(tenantId).stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public CourseResponse findById(Long id) {
        String tenantId = requireTenant();
        Course course = courseRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> Exceptions.notFound("Course not found"));
        return toResponse(course);
    }

    @Transactional
    public CourseResponse create(CourseRequest request) {
        requireWriteRole();
        String tenantId = requireTenant();

        if (courseRepository.existsByTenantIdAndCourseCode(tenantId, request.getCourseCode())) {
            throw Exceptions.conflict("Course code already exists for this tenant");
        }

        Course course = courseRepository.save(Course.builder()
                .tenantId(tenantId)
                .courseCode(request.getCourseCode())
                .courseName(request.getCourseName())
                .duration(request.getDuration())
                .status(request.getStatus())
                .build());

        courseEventPublisher.publish(CourseEvent.of(
                CourseEvent.CREATED, course.getId(), tenantId, course.getCourseCode(), course.getCourseName()));

        log.info("Created course id={} tenant={}", course.getId(), tenantId);
        return toResponse(course);
    }

    @Transactional
    public CourseResponse update(Long id, CourseRequest request) {
        requireWriteRole();
        String tenantId = requireTenant();

        Course course = courseRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> Exceptions.notFound("Course not found"));

        if (courseRepository.existsByTenantIdAndCourseCodeAndIdNot(tenantId, request.getCourseCode(), id)) {
            throw Exceptions.conflict("Course code already exists for this tenant");
        }

        course.setCourseCode(request.getCourseCode());
        course.setCourseName(request.getCourseName());
        course.setDuration(request.getDuration());
        course.setStatus(request.getStatus());

        Course saved = courseRepository.save(course);
        courseEventPublisher.publish(CourseEvent.of(
                CourseEvent.UPDATED, saved.getId(), tenantId, saved.getCourseCode(), saved.getCourseName()));
        return toResponse(saved);
    }

    @Transactional
    public void delete(Long id) {
        requireWriteRole();
        String tenantId = requireTenant();
        Course course = courseRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> Exceptions.notFound("Course not found"));

        courseEventPublisher.publish(CourseEvent.of(
                CourseEvent.DELETED, course.getId(), tenantId, course.getCourseCode(), course.getCourseName()));
        courseRepository.delete(course);
        log.info("Deleted course id={} tenant={}", id, tenantId);
    }

    private String requireTenant() {
        String tenantId = TenantContext.getTenantId();
        if (tenantId == null || tenantId.isBlank()) {
            throw Exceptions.unauthorized("Tenant context missing");
        }
        return tenantId;
    }

    private void requireWriteRole() {
        String role = TenantContext.getRole();
        if (!Role.SUPER_ADMIN.name().equals(role) && !Role.TENANT_ADMIN.name().equals(role)) {
            throw Exceptions.forbidden("USER role cannot modify courses");
        }
    }

    private CourseResponse toResponse(Course course) {
        return CourseResponse.builder()
                .id(course.getId())
                .tenantId(course.getTenantId())
                .courseCode(course.getCourseCode())
                .courseName(course.getCourseName())
                .duration(course.getDuration())
                .status(course.getStatus())
                .createdAt(course.getCreatedAt())
                .updatedAt(course.getUpdatedAt())
                .build();
    }
}
