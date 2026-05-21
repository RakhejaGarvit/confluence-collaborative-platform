package com.collaboration.security;

import com.collaboration.exception.ForbiddenException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;

/**
 * Utility class to extract authenticated user information from JWT tokens.
 * Eliminates repeated token extraction logic across controllers.
 */
@Component
public class SecurityUtils {

    private final JwtUtil jwtUtil;

    public SecurityUtils(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    /**
     * Extracts the authenticated user's ID from the Authorization header.
     */
    public Long getCurrentUserId(HttpServletRequest request) {
        String auth = request.getHeader("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            throw new ForbiddenException("Authentication required");
        }
        return jwtUtil.extractUserId(auth.substring(7));
    }
}
