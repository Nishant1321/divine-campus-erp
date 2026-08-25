package com.erp.course.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class CourseResponse {
    private Long id;
    private String tenantId;
    private String courseCode;
    private String courseName;
    private Integer duration;
    private String status;
    private Instant createdAt;
    private Instant updatedAt;
}
