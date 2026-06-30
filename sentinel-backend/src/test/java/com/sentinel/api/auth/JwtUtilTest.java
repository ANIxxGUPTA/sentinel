package com.sentinel.api.auth;

import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JwtUtilTest {

    @Test
    void testGenerateAndVerifyToken() {
        JwtUtil jwtUtil = new JwtUtil("test-secret");
        List<String> repos = Arrays.asList("repo1", "repo2");
        
        String token = jwtUtil.generateToken("user123", "test@example.com", repos);
        assertNotNull(token);
        
        DecodedJWT decoded = jwtUtil.verifyToken(token);
        assertEquals("user123", decoded.getClaim("userId").asString());
        assertEquals("test@example.com", decoded.getClaim("email").asString());
        
        List<String> decodedRepos = decoded.getClaim("repoAccess").asList(String.class);
        assertEquals(2, decodedRepos.size());
        assertTrue(decodedRepos.contains("repo1"));
    }

    @Test
    void testInvalidTokenThrows() {
        JwtUtil jwtUtil = new JwtUtil("test-secret");
        assertThrows(JWTVerificationException.class, () -> jwtUtil.verifyToken("invalid.token.string"));
    }
}
