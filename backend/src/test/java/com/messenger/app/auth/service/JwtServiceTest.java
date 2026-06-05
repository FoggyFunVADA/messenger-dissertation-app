package com.messenger.app.auth.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secret",
                "test-secret-key-that-is-long-enough-for-hmac-sha256-algorithm");
        ReflectionTestUtils.setField(jwtService, "expirationMs", 3600000L);
    }

    @Test
    void generatesAndValidatesToken() {
        String token = jwtService.generateToken("user-123");
        assertNotNull(token);
        assertEquals("user-123", jwtService.extractUserId(token));

        User userDetails = new User("user-123", "pass", List.of());
        assertTrue(jwtService.isTokenValid(token, userDetails));
    }
}
