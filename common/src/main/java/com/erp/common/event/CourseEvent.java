package com.erp.common.event;

import java.time.Instant;

public record CourseEvent(
        String eventType,
        Long courseId,
        String tenantId,
        String courseCode,
        String courseName,
        Instant occurredAt
) {
    public static final String CREATED = "COURSE_CREATED";
    public static final String UPDATED = "COURSE_UPDATED";
    public static final String DELETED = "COURSE_DELETED";

    public static CourseEvent of(String eventType, Long courseId, String tenantId, String courseCode, String courseName) {
        return new CourseEvent(eventType, courseId, tenantId, courseCode, courseName, Instant.now());
    }
}
