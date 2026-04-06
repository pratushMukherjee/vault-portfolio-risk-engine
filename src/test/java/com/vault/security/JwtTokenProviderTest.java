package com.vault.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class JwtTokenProviderTest {

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Test
    void generateAndValidateToken_ExtractsCorrectClaims() {
        String token = jwtTokenProvider.generateToken("testuser", "TRADER");

        assertNotNull(token);
        assertTrue(jwtTokenProvider.validateToken(token));

        String extractedUsername = jwtTokenProvider.extractUsername(token);
        assertEquals("testuser", extractedUsername);

        String extractedRole = jwtTokenProvider.extractRole(token);
        assertEquals("TRADER", extractedRole);
    }

    @Test
    void validateToken_WithTamperedToken_ReturnsFalse() {
        String validToken = jwtTokenProvider.generateToken("testuser", "ADMIN");
        assertTrue(jwtTokenProvider.validateToken(validToken));

        // Tamper with the token by modifying a character in the signature
        String tamperedToken = validToken.substring(0, validToken.length() - 5) + "XXXXX";
        assertFalse(jwtTokenProvider.validateToken(tamperedToken),
                "Tampered token should fail validation");

        // Completely invalid token
        assertFalse(jwtTokenProvider.validateToken("not.a.valid.jwt.token"),
                "Garbage string should fail validation");

        // Empty/null
        assertFalse(jwtTokenProvider.validateToken(""),
                "Empty string should fail validation");
    }
}
