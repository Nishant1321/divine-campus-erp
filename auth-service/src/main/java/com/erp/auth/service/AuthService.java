package com.erp.auth.service;

import com.erp.auth.dto.*;
import com.erp.auth.entity.RefreshToken;
import com.erp.auth.entity.Tenant;
import com.erp.auth.entity.UserAccount;
import com.erp.auth.messaging.TenantEventPublisher;
import com.erp.auth.repository.RefreshTokenRepository;
import com.erp.auth.repository.RoleRepository;
import com.erp.auth.repository.TenantRepository;
import com.erp.auth.repository.UserAccountRepository;
import com.erp.common.event.TenantEvent;
import com.erp.common.exception.Exceptions;
import com.erp.common.security.JwtTokenProvider;
import com.erp.common.security.Role;
import com.erp.common.tenant.TenantContext;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserAccountRepository userAccountRepository;
    private final TenantRepository tenantRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final TenantEventPublisher tenantEventPublisher;

    @Transactional
    public AuthResponse login(LoginRequest request) {
        UserAccount user = userAccountRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> Exceptions.unauthorized("Invalid username or password"));

        if (!user.isActive()) {
            throw Exceptions.forbidden("User account is inactive");
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw Exceptions.unauthorized("Invalid username or password");
        }

        Tenant tenant = tenantRepository.findByTenantCode(user.getTenantId())
                .orElseThrow(() -> Exceptions.unauthorized("Tenant not found"));

        if (!"ACTIVE".equalsIgnoreCase(tenant.getStatus()) && !Role.SUPER_ADMIN.name().equals(user.getRole())) {
            throw Exceptions.forbidden("Tenant is not active");
        }

        String accessToken = jwtTokenProvider.generateAccessToken(
                user.getId(), user.getUsername(), user.getTenantId(), user.getRole());
        String refreshTokenValue = jwtTokenProvider.generateRefreshToken(user.getId(), user.getUsername());

        refreshTokenRepository.save(RefreshToken.builder()
                .userId(user.getId())
                .token(refreshTokenValue)
                .expiresAt(Instant.now().plusMillis(jwtTokenProvider.getRefreshTokenExpirationMs()))
                .revoked(false)
                .build());

        log.info("User logged in userId={} tenant={}", user.getId(), user.getTenantId());

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshTokenValue)
                .user(AuthResponse.UserInfo.builder()
                        .id(user.getId())
                        .name(user.getName())
                        .role(user.getRole())
                        .tenantId(user.getTenantId())
                        .tenantName(tenant.getTenantName())
                        .username(user.getUsername())
                        .build())
                .build();
    }

    @Transactional
    public AuthResponse refresh(RefreshTokenRequest request) {
        RefreshToken stored = refreshTokenRepository.findByToken(request.getRefreshToken())
                .orElseThrow(() -> Exceptions.unauthorized("Invalid refresh token"));

        if (stored.isRevoked() || stored.getExpiresAt().isBefore(Instant.now())) {
            throw Exceptions.unauthorized("Refresh token expired or revoked");
        }

        if (!jwtTokenProvider.validateToken(request.getRefreshToken())) {
            throw Exceptions.unauthorized("Invalid refresh token");
        }

        UserAccount user = userAccountRepository.findById(stored.getUserId())
                .orElseThrow(() -> Exceptions.unauthorized("User not found"));

        Tenant tenant = tenantRepository.findByTenantCode(user.getTenantId())
                .orElseThrow(() -> Exceptions.unauthorized("Tenant not found"));

        refreshTokenRepository.delete(stored);
        refreshTokenRepository.flush();

        String accessToken = jwtTokenProvider.generateAccessToken(
                user.getId(), user.getUsername(), user.getTenantId(), user.getRole());
        String newRefresh = jwtTokenProvider.generateRefreshToken(user.getId(), user.getUsername());

        refreshTokenRepository.save(RefreshToken.builder()
                .userId(user.getId())
                .token(newRefresh)
                .expiresAt(Instant.now().plusMillis(jwtTokenProvider.getRefreshTokenExpirationMs()))
                .revoked(false)
                .build());

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(newRefresh)
                .user(AuthResponse.UserInfo.builder()
                        .id(user.getId())
                        .name(user.getName())
                        .role(user.getRole())
                        .tenantId(user.getTenantId())
                        .tenantName(tenant.getTenantName())
                        .username(user.getUsername())
                        .build())
                .build();
    }

    @Transactional
    public TenantResponse createTenant(CreateTenantRequest request) {
        requireRole(Role.SUPER_ADMIN);

        if (tenantRepository.existsByTenantCode(request.getTenantCode())) {
            throw Exceptions.conflict("Tenant code already exists");
        }

        Tenant tenant = tenantRepository.save(Tenant.builder()
                .tenantCode(request.getTenantCode())
                .tenantName(request.getTenantName())
                .email(request.getEmail())
                .status("ACTIVE")
                .build());

        tenantEventPublisher.publish(TenantEvent.of(
                TenantEvent.CREATED, tenant.getTenantCode(), tenant.getTenantCode(), tenant.getStatus()));

        return toTenantResponse(tenant);
    }

    @Transactional
    public TenantResponse updateTenantStatus(String tenantCode, String status) {
        requireRole(Role.SUPER_ADMIN);

        Tenant tenant = tenantRepository.findByTenantCode(tenantCode)
                .orElseThrow(() -> Exceptions.notFound("Tenant not found"));

        tenant.setStatus(status.toUpperCase());
        Tenant saved = tenantRepository.save(tenant);

        String eventType = "ACTIVE".equalsIgnoreCase(status) ? TenantEvent.ACTIVATED : TenantEvent.DEACTIVATED;
        tenantEventPublisher.publish(TenantEvent.of(eventType, saved.getTenantCode(), saved.getTenantCode(), saved.getStatus()));

        return toTenantResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<TenantResponse> listTenants() {
        requireRole(Role.SUPER_ADMIN);
        return tenantRepository.findAll().stream().map(this::toTenantResponse).toList();
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        String currentRole = TenantContext.getRole();
        if (currentRole == null) {
            throw Exceptions.unauthorized("Authentication required");
        }

        Role roleEnum;
        try {
            roleEnum = Role.valueOf(request.getRole());
        } catch (IllegalArgumentException ex) {
            throw Exceptions.badRequest("Invalid role");
        }

        if (roleRepository.findByName(roleEnum.name()).isEmpty()) {
            throw Exceptions.badRequest("Role is not registered: " + roleEnum.name());
        }

        String targetTenantId;
        if (Role.SUPER_ADMIN.name().equals(currentRole)) {
            targetTenantId = request.getTenantId();
            if (targetTenantId == null || targetTenantId.isBlank()) {
                throw Exceptions.badRequest("tenantId is required for SUPER_ADMIN");
            }
        } else if (Role.TENANT_ADMIN.name().equals(currentRole)) {
            if (roleEnum == Role.SUPER_ADMIN) {
                throw Exceptions.forbidden("TENANT_ADMIN cannot create SUPER_ADMIN");
            }
            targetTenantId = TenantContext.getTenantId();
        } else {
            throw Exceptions.forbidden("Insufficient permissions to create users");
        }

        if (!tenantRepository.existsByTenantCode(targetTenantId)) {
            throw Exceptions.notFound("Tenant not found");
        }

        if (userAccountRepository.existsByUsername(request.getUsername())) {
            throw Exceptions.conflict("Username already exists");
        }

        UserAccount user = userAccountRepository.save(UserAccount.builder()
                .tenantId(targetTenantId)
                .username(request.getUsername())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .name(request.getName())
                .role(roleEnum.name())
                .active(true)
                .build());

        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .name(user.getName())
                .role(user.getRole())
                .tenantId(user.getTenantId())
                .active(user.isActive())
                .build();
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listUsers() {
        String role = TenantContext.getRole();
        if (Role.SUPER_ADMIN.name().equals(role)) {
            return userAccountRepository.findAll().stream().map(this::toUserResponse).toList();
        }
        if (Role.TENANT_ADMIN.name().equals(role)) {
            return userAccountRepository.findByTenantId(TenantContext.getTenantId()).stream()
                    .map(this::toUserResponse).toList();
        }
        throw Exceptions.forbidden("Insufficient permissions");
    }

    private void requireRole(Role role) {
        if (!role.name().equals(TenantContext.getRole())) {
            throw Exceptions.forbidden("Only " + role.name() + " can perform this action");
        }
    }

    private TenantResponse toTenantResponse(Tenant tenant) {
        return TenantResponse.builder()
                .id(tenant.getId())
                .tenantCode(tenant.getTenantCode())
                .tenantName(tenant.getTenantName())
                .email(tenant.getEmail())
                .status(tenant.getStatus())
                .createdAt(tenant.getCreatedAt())
                .updatedAt(tenant.getUpdatedAt())
                .build();
    }

    private UserResponse toUserResponse(UserAccount user) {
        return UserResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .name(user.getName())
                .role(user.getRole())
                .tenantId(user.getTenantId())
                .active(user.isActive())
                .build();
    }
}
