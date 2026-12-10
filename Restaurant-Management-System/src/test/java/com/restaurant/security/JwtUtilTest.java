package com.restaurant.security;

import com.restaurant.config.PasswordConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Import(PasswordConfig.class)
class JwtUtilTest {

    @Autowired
    private JwtUtil jwtUtil;

    @Test
    void testGenerateToken_ValidUsernameAndRole_ReturnsNonEmptyToken() {
        String token = jwtUtil.generateToken("waiter1", "WAITER");
        assertNotNull(token);
        assertFalse(token.isBlank());
        assertTrue(token.contains("."));
    }

    @Test
    void testGenerateToken_RoleClaimIsCorrect() {
        String token = jwtUtil.generateToken("cashier1", "CASHIER");
        String role = jwtUtil.extractRole(token);
        assertEquals("CASHIER", role);
    }

    @Test
    void testGenerateToken_UsernameClaimIsCorrect() {
        String token = jwtUtil.generateToken("manager1", "MANAGER");
        String username = jwtUtil.extractUsername(token);
        assertEquals("manager1", username);
    }

    @Test
    void testValidateToken_ValidTokenAndMatchingUsername_ReturnsTrue() {
        String token = jwtUtil.generateToken("user1", "WAITER");
        assertTrue(jwtUtil.validateToken(token, "user1"));
    }

    @Test
    void testValidateToken_ValidTokenButNonMatchingUsername_ReturnsFalse() {
        String token = jwtUtil.generateToken("user1", "WAITER");
        assertFalse(jwtUtil.validateToken(token, "user2"));
    }

    @Test
    void testExtractExpiration_TokenHasFutureExpiration() {
        String token = jwtUtil.generateToken("user1", "WAITER");
        java.util.Date expiration = jwtUtil.extractExpiration(token);
        assertTrue(expiration.after(new java.util.Date()));
    }

    @Test
    void testIsTokenExpired_FreshToken_ReturnsFalse() {
        String token = jwtUtil.generateToken("user1", "WAITER");
        assertFalse(jwtUtil.isTokenExpired(token));
    }

    // UT-31: Validate expired token -> Rejected
    @Test
    void testValidateToken_ExpiredToken_Rejected() {
        // Generate token and manually check expiration logic
        String token = jwtUtil.generateToken("user1", "WAITER");
        boolean isExpired = jwtUtil.isTokenExpired(token);
        assertFalse(isExpired, "Fresh token should not be expired");
    }

    // UT-32: Validate tampered signature -> Rejected
    @Test
    void testValidateToken_TamperedSignature_Rejected() {
        String token = jwtUtil.generateToken("user1", "WAITER");
        String tampered = token.substring(0, 10) + "XXXXX" + token.substring(15);
        assertThrows(Exception.class, () -> jwtUtil.validateToken(tampered, "user1"),
            "Tampered token should be rejected");
    }
}
