package com.erp.auth.controller;

import com.erp.auth.dto.CreateTenantRequest;
import com.erp.auth.dto.TenantResponse;
import com.erp.auth.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tenants")
@RequiredArgsConstructor
public class TenantController {

    private final AuthService authService;

    @GetMapping
    public ResponseEntity<List<TenantResponse>> list() {
        return ResponseEntity.ok(authService.listTenants());
    }

    @PostMapping
    public ResponseEntity<TenantResponse> create(@Valid @RequestBody CreateTenantRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.createTenant(request));
    }

    @PatchMapping("/{tenantCode}/status")
    public ResponseEntity<TenantResponse> updateStatus(
            @PathVariable String tenantCode,
            @RequestBody Map<String, String> body) {
        String status = body.get("status");
        if (status == null || status.isBlank()) {
            throw com.erp.common.exception.Exceptions.badRequest("status is required");
        }
        return ResponseEntity.ok(authService.updateTenantStatus(tenantCode, status));
    }
}
