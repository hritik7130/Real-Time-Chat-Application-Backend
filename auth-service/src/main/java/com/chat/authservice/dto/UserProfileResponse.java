package com.chat.authservice.dto;

import com.chat.authservice.domain.UserStatus;

import java.time.Instant;
import java.util.UUID;

public record UserProfileResponse(
        UUID userId,
        String username,
        String email,
        String fullName,
        String avatarUrl,
        String bio,
        UserStatus status,
        boolean isActive,
        Instant lastSeenAt,
        Instant createdAt
) {
}
