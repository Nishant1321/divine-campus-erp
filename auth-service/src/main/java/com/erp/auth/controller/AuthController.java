package com.erp.auth.controller;

import com.erp.auth.dto.AuthResponse;
import com.erp.auth.entity.Tenant;
import com.erp.auth.entity.UserAccount;
import com.erp.auth.repository.TenantRepository;
import com.erp.auth.repository.UserAccountRepository;
import com.erp.auth.dto.*;
import com.erp.auth.service.AuthService;
import com.erp.common.exception.Exceptions;
import com.erp.common.tenant.TenantContext;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UserAccountRepository userAccountRepository;
    private final TenantRepository tenantRepository;

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(authService.refresh(request));
    }

    @GetMapping("/me")
    public ResponseEntity<AuthResponse.UserInfo> me() {
        Long userId = TenantContext.getUserId();
        if (userId == null) {
            throw Exceptions.unauthorized("Not authenticated");
        }
        UserAccount user = userAccountRepository.findById(userId)
                .orElseThrow(() -> Exceptions.notFound("User not found"));
        Tenant tenant = tenantRepository.findByTenantCode(user.getTenantId())
                .orElseThrow(() -> Exceptions.notFound("Tenant not found"));
        return ResponseEntity.ok(AuthResponse.UserInfo.builder()
                .id(user.getId())
                .name(user.getName())
                .role(user.getRole())
                .tenantId(user.getTenantId())
                .tenantName(tenant.getTenantName())
                .username(user.getUsername())
                .build());
    }
}
