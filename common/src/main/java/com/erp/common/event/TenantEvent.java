package com.erp.common.event;

import java.time.Instant;

public record TenantEvent(
        String eventType,
        String tenantId,
        String tenantCode,
        String status,
        Instant occurredAt
) {
    public static final String CREATED = "TENANT_CREATED";
    public static final String DEACTIVATED = "TENANT_DEACTIVATED";
    public static final String ACTIVATED = "TENANT_ACTIVATED";

    public static TenantEvent of(String eventType, String tenantId, String tenantCode, String status) {
        return new TenantEvent(eventType, tenantId, tenantCode, status, Instant.now());
    }
}
