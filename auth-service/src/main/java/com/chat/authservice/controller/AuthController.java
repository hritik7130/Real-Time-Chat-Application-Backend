package com.chat.authservice.controller;

import com.chat.authservice.domain.User;
import com.chat.authservice.dto.*;
import com.chat.authservice.exception.UnauthorizedException;
import com.chat.authservice.repository.UserRepository;
import com.chat.authservice.service.AuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/auth")
@Validated
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UserRepository userRepository;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.ok(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(authService.refreshToken(request));
    }

    @PostMapping("/validate")
    public ResponseEntity<TokenValidationResponse> validate(@Valid @RequestBody ValidateTokenRequest request) {
        return ResponseEntity.ok(authService.validateToken(request));
    }

    @GetMapping("/profile")
    public ResponseEntity<UserProfileResponse> profile(Authentication authentication) {
        return ResponseEntity.ok(authService.getProfile(resolveCurrentUserId(authentication)));
    }

    @GetMapping("/{userId}")
    public ResponseEntity<UserProfileResponse> getById(@PathVariable UUID userId) {
        return ResponseEntity.ok(authService.getProfile(userId));
    }

    @PutMapping("/profile")
    public ResponseEntity<UserProfileResponse> updateProfile(Authentication authentication,
                                                             @Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(authService.updateProfile(resolveCurrentUserId(authentication), request));
    }

    @PutMapping("/password")
    public ResponseEntity<ApiResponse> changePassword(Authentication authentication,
                                                      @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(resolveCurrentUserId(authentication), request);
        return ResponseEntity.ok(ApiResponse.ok("Password changed successfully"));
    }

    @GetMapping("/search")
    public ResponseEntity<List<UserProfileResponse>> search(@RequestParam @NotBlank String query) {
        return ResponseEntity.ok(authService.searchUsers(query));
    }

    @PutMapping("/status")
    public ResponseEntity<UserProfileResponse> updateStatus(Authentication authentication,
                                                            @Valid @RequestBody UpdateStatusRequest request) {
        return ResponseEntity.ok(authService.updateStatus(resolveCurrentUserId(authentication), request.status()));
    }

    private UUID resolveCurrentUserId(Authentication authentication) {
        String username = authentication.getName();
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UnauthorizedException("User not found in security context"));
        return user.getUserId();
    }
}
