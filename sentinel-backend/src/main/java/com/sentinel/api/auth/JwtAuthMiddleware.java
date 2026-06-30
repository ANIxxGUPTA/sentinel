package com.sentinel.api.auth;

import com.auth0.jwt.interfaces.DecodedJWT;
import com.sentinel.api.exceptions.UnauthorizedException;
import io.javalin.http.Context;
import io.javalin.http.Handler;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class JwtAuthMiddleware implements Handler {

    private final JwtUtil jwtUtil;

    public JwtAuthMiddleware(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public void handle(@NotNull Context ctx) throws Exception {
        String authHeader = ctx.header("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            throw new UnauthorizedException("Missing or invalid Authorization header");
        }

        String token = authHeader.substring(7);
        try {
            DecodedJWT jwt = jwtUtil.verifyToken(token);
            ctx.attribute("userId", jwt.getClaim("userId").asString());
            ctx.attribute("email", jwt.getClaim("email").asString());
            
            List<String> repoAccess = jwt.getClaim("repoAccess").asList(String.class);
            ctx.attribute("repoAccess", repoAccess);
        } catch (Exception e) {
            throw new UnauthorizedException("Invalid or expired token");
        }
    }
}
