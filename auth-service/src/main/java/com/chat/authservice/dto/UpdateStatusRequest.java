package com.chat.authservice.dto;

import com.chat.authservice.domain.UserStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequest(
        @NotNull UserStatus status
) {
}
