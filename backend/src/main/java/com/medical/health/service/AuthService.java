package com.medical.health.service;

import com.medical.health.dto.AuthResponse;
import com.medical.health.dto.LoginRequest;
import com.medical.health.dto.RefreshTokenRequest;
import com.medical.health.dto.RegisterRequest;

public interface AuthService {
    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    AuthResponse refreshToken(RefreshTokenRequest request);

    void logout(String username);
}
