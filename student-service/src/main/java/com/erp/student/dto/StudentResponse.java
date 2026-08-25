package com.erp.student.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class StudentResponse {
    private Long id;
    private String tenantId;
    private String studentCode;
    private String name;
    private String email;
    private String mobile;
    private Long courseId;
    private Instant createdAt;
    private Instant updatedAt;
}
