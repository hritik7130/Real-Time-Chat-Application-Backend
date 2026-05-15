package com.chat.authservice.service.impl;

import com.chat.authservice.domain.User;
import com.chat.authservice.domain.UserStatus;
import com.chat.authservice.dto.*;
import com.chat.authservice.exception.ApiException;
import com.chat.authservice.exception.ResourceNotFoundException;
import com.chat.authservice.exception.UnauthorizedException;
import com.chat.authservice.repository.UserRepository;
import com.chat.authservice.security.JwtService;
import com.chat.authservice.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.email())) {
            throw new ApiException("Email is already in use");
        }
        if (userRepository.existsByUsername(request.username())) {
            throw new ApiException("Username is already in use");
        }

        User user = new User();
        user.setUserId(UUID.randomUUID());
        user.setUsername(request.username());
        user.setEmail(request.email().toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName());
        user.setStatus(UserStatus.ONLINE);
        user.setActive(true);
        user.setCreatedAt(Instant.now());
        user.setLastSeenAt(Instant.now());

        user = userRepository.save(user);
        return buildAuthResponse(user);
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.emailOrUsername(), request.password())
        );

        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new UnauthorizedException("Invalid credentials"));
        return buildAuthResponse(user);
    }

    @Override
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String refreshToken = request.refreshToken();
        String username = jwtService.extractUsername(refreshToken);
        String tokenType = jwtService.extractTokenType(refreshToken);

        if (!"refresh".equals(tokenType)) {
            throw new UnauthorizedException("Invalid refresh token");
        }

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UnauthorizedException("Refresh token is invalid"));

        UserDetails userDetails = toUserDetails(user);
        if (!jwtService.isTokenValid(refreshToken, userDetails)) {
            throw new UnauthorizedException("Refresh token expired or invalid");
        }

        return new AuthResponse(
                jwtService.generateAccessToken(user.getUserId(), userDetails),
                jwtService.generateRefreshToken(user.getUserId(), userDetails),
                "Bearer",
                900,
                toProfile(user)
        );
    }

    @Override
    public TokenValidationResponse validateToken(ValidateTokenRequest request) {
        try {
            String username = jwtService.extractUsername(request.token());
            User user = userRepository.findByUsername(username)
                    .orElseThrow(() -> new UnauthorizedException("Token user not found"));
            boolean valid = jwtService.isTokenValid(request.token(), toUserDetails(user));
            return new TokenValidationResponse(valid, valid ? user.getUserId() : null, valid ? user.getUsername() : null);
        } catch (Exception e) {
            return new TokenValidationResponse(false, null, null);
        }
    }

    @Override
    public UserProfileResponse getProfile(UUID userId) {
        return toProfile(getUserById(userId));
    }

    @Override
    @Transactional
    public UserProfileResponse updateProfile(UUID userId, UpdateProfileRequest request) {
        User user = getUserById(userId);
        user.setFullName(request.fullName());
        user.setAvatarUrl(request.avatarUrl());
        user.setBio(request.bio());
        user = userRepository.save(user);
        return toProfile(user);
    }

    @Override
    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        User user = getUserById(userId);
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new UnauthorizedException("Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
    }

    @Override
    public List<UserProfileResponse> searchUsers(String query) {
        return userRepository.findTop20ByUsernameContainingIgnoreCaseAndIsActiveTrue(query).stream()
                .map(this::toProfile)
                .toList();
    }

    @Override
    @Transactional
    public UserProfileResponse updateStatus(UUID userId, UserStatus status) {
        User user = getUserById(userId);
        user.setStatus(status);
        user.setLastSeenAt(Instant.now());
        return toProfile(userRepository.save(user));
    }

    private AuthResponse buildAuthResponse(User user) {
        UserDetails userDetails = toUserDetails(user);
        return new AuthResponse(
                jwtService.generateAccessToken(user.getUserId(), userDetails),
                jwtService.generateRefreshToken(user.getUserId(), userDetails),
                "Bearer",
                900,
                toProfile(user)
        );
    }

    private User getUserById(UUID userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private UserDetails toUserDetails(User user) {
        return org.springframework.security.core.userdetails.User
                .withUsername(user.getUsername())
                .password(user.getPasswordHash())
                .authorities("ROLE_USER")
                .accountLocked(!user.isActive())
                .disabled(!user.isActive())
                .build();
    }

    private UserProfileResponse toProfile(User user) {
        return new UserProfileResponse(
                user.getUserId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getAvatarUrl(),
                user.getBio(),
                user.getStatus(),
                user.isActive(),
                user.getLastSeenAt(),
                user.getCreatedAt()
        );
    }
}
