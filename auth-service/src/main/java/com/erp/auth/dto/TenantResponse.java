package com.erp.auth.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class TenantResponse {
    private Long id;
    private String tenantCode;
    private String tenantName;
    private String email;
    private String status;
    private Instant createdAt;
    private Instant updatedAt;
}
