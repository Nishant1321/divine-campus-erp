package com.erp.common.security;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtTokenProviderTest {

    private JwtTokenProvider provider;

    @BeforeEach
    void setUp() {
        provider = new JwtTokenProvider(
                "MultiTenantErpJwtSecretKeyMustBeAtLeast256BitsLongForHS256Algorithm!",
                3600000,
                604800000
        );
    }

    @Test
    void generatesAndParsesAccessTokenWithTenantClaims() {
        String token = provider.generateAccessToken(101L, "admin@collegeA.com", "COLLEGE001", "TENANT_ADMIN");
        assertTrue(provider.validateToken(token));

        Claims claims = provider.parseClaims(token);
        assertEquals("admin@collegeA.com", claims.getSubject());
        assertEquals(101L, provider.getUserId(claims));
        assertEquals("COLLEGE001", provider.getTenantId(claims));
        assertEquals("TENANT_ADMIN", provider.getRole(claims));
    }

    @Test
    void rejectsTamperedToken() {
        String token = provider.generateAccessToken(1L, "user", "COLLEGE001", "USER");
        assertFalse(provider.validateToken(token + "x"));
    }

    @Test
    void detectsExpiredToken() {
        JwtTokenProvider shortLived = new JwtTokenProvider(
                "MultiTenantErpJwtSecretKeyMustBeAtLeast256BitsLongForHS256Algorithm!",
                -1000,
                604800000
        );
        String token = shortLived.generateAccessToken(1L, "user", "COLLEGE001", "USER");
        assertTrue(shortLived.isExpired(token));
        assertFalse(shortLived.validateToken(token));
    }
}
