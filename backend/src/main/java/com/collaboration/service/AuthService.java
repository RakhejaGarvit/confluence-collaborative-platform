package com.collaboration.service;

import com.collaboration.dto.request.RegisterRequest;
import com.collaboration.dto.request.LoginRequest;
import com.collaboration.dto.response.AuthResponse;

/**
 * Service contract for authentication operations.
 * Handles user registration, login, and token refresh.
 */
public interface AuthService {

    /**
     * Registers a new user and returns JWT tokens.
     */
    AuthResponse register(RegisterRequest request);

    /**
     * Authenticates a user and returns JWT tokens.
     */
    AuthResponse login(LoginRequest request);

    /**
     * Validates a refresh token and returns a new access token.
     */
    AuthResponse refresh(String refreshToken);
}
