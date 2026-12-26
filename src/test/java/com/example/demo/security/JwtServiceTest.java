package com.example.demo.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(Base64.getEncoder().encodeToString(new byte[32]));
    }

    @Test
    void generatesAndExtractsUsernameFromToken() {
        String token = jwtService.generateToken("alice");

        assertEquals("alice", jwtService.extractUsername(token));
        assertTrue(jwtService.isTokenValid(token, "alice"));
    }

    @Test
    void rejectsTokenForDifferentUsername() {
        String token = jwtService.generateToken("alice");

        assertFalse(jwtService.isTokenValid(token, "bob"));
    }

    @Test
    void rejectsTamperedAndMalformedTokens() {
        String[] parts = jwtService.generateToken("alice").split("\\.");
        String tamperedSignature = (parts[2].charAt(0) == 'A' ? "B" : "A") + parts[2].substring(1);
        String tamperedToken = parts[0] + "." + parts[1] + "." + tamperedSignature;

        assertFalse(jwtService.isTokenValid(tamperedToken, "alice"));
        assertFalse(jwtService.isTokenValid("not-a-jwt", "alice"));
    }

    @Test
    void rejectsSecretShorterThanHs256Minimum() {
        String weakSecret = Base64.getEncoder().encodeToString("short".getBytes());

        assertThrows(IllegalArgumentException.class, () -> new JwtService(weakSecret));
    }
}