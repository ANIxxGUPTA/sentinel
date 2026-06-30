package com.sentinel.api.auth;

import com.sentinel.api.exceptions.ValidationException;
import io.javalin.http.Context;

import java.util.Arrays;

public class AuthController {

    private final GitHubOAuthClient oauthClient;
    private final JwtUtil jwtUtil;

    public AuthController(GitHubOAuthClient oauthClient, JwtUtil jwtUtil) {
        this.oauthClient = oauthClient;
        this.jwtUtil = jwtUtil;
    }

    public void githubCallback(Context ctx) {
        String code = ctx.queryParam("code");
        if (code == null || code.isEmpty()) {
            throw new ValidationException("Missing OAuth code");
        }

        try {
            String accessToken = oauthClient.exchangeCodeForToken(code);
            GitHubOAuthClient.GitHubUser user = oauthClient.getUserProfile(accessToken);
            
            // Generate JWT (stubbing repo access for now)
            String token = jwtUtil.generateToken(user.login(), user.email(), Arrays.asList("sentinel-backend", "sentinel-frontend"));
            
            ctx.json("{\"token\":\"" + token + "\"}");
        } catch (Exception e) {
            ctx.status(500).json("{\"error\":\"Authentication failed\"}");
        }
    }

    public void deviceLogin(Context ctx) {
        ctx.html("<h1>Please login via CLI using a device code. (Mock Endpoint)</h1>");
    }
}
