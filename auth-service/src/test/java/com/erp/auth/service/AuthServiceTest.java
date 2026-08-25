package com.erp.auth.service;

import com.erp.auth.dto.LoginRequest;
import com.erp.auth.entity.Tenant;
import com.erp.auth.entity.UserAccount;
import com.erp.auth.messaging.TenantEventPublisher;
import com.erp.auth.repository.RefreshTokenRepository;
import com.erp.auth.repository.RoleRepository;
import com.erp.auth.repository.TenantRepository;
import com.erp.auth.repository.UserAccountRepository;
import com.erp.common.exception.ApiException;
import com.erp.common.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserAccountRepository userAccountRepository;
    @Mock private TenantRepository tenantRepository;
    @Mock private RefreshTokenRepository refreshTokenRepository;
    @Mock private RoleRepository roleRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtTokenProvider jwtTokenProvider;
    @Mock private TenantEventPublisher tenantEventPublisher;

    @InjectMocks
    private AuthService authService;

    private UserAccount user;
    private Tenant tenant;

    @BeforeEach
    void setUp() {
        user = UserAccount.builder()
                .id(1L)
                .username("admin@collegeA.com")
                .passwordHash("hash")
                .name("College A Admin")
                .role("TENANT_ADMIN")
                .tenantId("COLLEGE001")
                .active(true)
                .build();
        tenant = Tenant.builder()
                .id(1L)
                .tenantCode("COLLEGE001")
                .tenantName("ABC College")
                .email("admin@collegeA.com")
                .status("ACTIVE")
                .build();
    }

    @Test
    void validLoginReturnsTokensAndTenant() {
        LoginRequest request = new LoginRequest();
        request.setUsername("admin@collegeA.com");
        request.setPassword("password");

        when(userAccountRepository.findByUsername("admin@collegeA.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password", "hash")).thenReturn(true);
        when(tenantRepository.findByTenantCode("COLLEGE001")).thenReturn(Optional.of(tenant));
        when(jwtTokenProvider.generateAccessToken(anyLong(), anyString(), anyString(), anyString())).thenReturn("access");
        when(jwtTokenProvider.generateRefreshToken(anyLong(), anyString())).thenReturn("refresh");
        when(jwtTokenProvider.getRefreshTokenExpirationMs()).thenReturn(604800000L);
        when(refreshTokenRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var response = authService.login(request);
        assertEquals("access", response.getAccessToken());
        assertEquals("refresh", response.getRefreshToken());
        assertEquals("COLLEGE001", response.getUser().getTenantId());
        assertEquals("TENANT_ADMIN", response.getUser().getRole());
    }

    @Test
    void invalidPasswordRejected() {
        LoginRequest request = new LoginRequest();
        request.setUsername("admin@collegeA.com");
        request.setPassword("wrong");

        when(userAccountRepository.findByUsername("admin@collegeA.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hash")).thenReturn(false);

        ApiException ex = assertThrows(ApiException.class, () -> authService.login(request));
        assertEquals(401, ex.getStatus().value());
    }
}
