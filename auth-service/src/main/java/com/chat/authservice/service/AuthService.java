package com.chat.authservice.service;

import com.chat.authservice.domain.UserStatus;
import com.chat.authservice.dto.*;

import java.util.List;
import java.util.UUID;

public interface AuthService {

    AuthResponse register(RegisterRequest request);

    AuthResponse login(LoginRequest request);

    AuthResponse refreshToken(RefreshTokenRequest request);

    TokenValidationResponse validateToken(ValidateTokenRequest request);

    UserProfileResponse getProfile(UUID userId);

    UserProfileResponse updateProfile(UUID userId, UpdateProfileRequest request);

    void changePassword(UUID userId, ChangePasswordRequest request);

    List<UserProfileResponse> searchUsers(String query);

    UserProfileResponse updateStatus(UUID userId, UserStatus status);
}
