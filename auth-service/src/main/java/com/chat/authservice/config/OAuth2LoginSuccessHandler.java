package com.chat.authservice.config;

import com.chat.authservice.domain.User;
import com.chat.authservice.domain.UserStatus;
import com.chat.authservice.repository.UserRepository;
import com.chat.authservice.security.JwtService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.time.Instant;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class OAuth2LoginSuccessHandler implements AuthenticationSuccessHandler {

    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final BCryptPasswordEncoder localPasswordEncoder = new BCryptPasswordEncoder();

    @Value("${app.oauth2.redirect-url}")
    private String redirectUrl;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        org.springframework.security.core.Authentication authentication) throws IOException, ServletException {
        OAuth2User oauthUser = (OAuth2User) authentication.getPrincipal();
        String email = oauthUser.getAttribute("email");
        String name = oauthUser.getAttribute("name");
        String avatar = oauthUser.getAttribute("picture");

        if (email == null) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Google account has no email");
            return;
        }

        User user = userRepository.findByEmail(email).orElseGet(() -> createOauthUser(email, name, avatar));
        UserDetails userDetails = new org.springframework.security.core.userdetails.User(
                user.getUsername(), user.getPasswordHash(), authentication.getAuthorities()
        );

        String accessToken = jwtService.generateAccessToken(user.getUserId(), userDetails);
        String refreshToken = jwtService.generateRefreshToken(user.getUserId(), userDetails);

        String targetUrl = UriComponentsBuilder.fromUriString(redirectUrl)
                .queryParam("accessToken", accessToken)
                .queryParam("refreshToken", refreshToken)
                .build()
                .toUriString();
        response.sendRedirect(targetUrl);
    }

    private User createOauthUser(String email, String fullName, String avatarUrl) {
        String baseUsername = email.substring(0, email.indexOf('@')).replaceAll("[^a-zA-Z0-9._-]", "");
        if (baseUsername.isBlank()) {
            baseUsername = "user";
        }

        String username = baseUsername;
        int suffix = 1;
        while (userRepository.existsByUsername(username)) {
            username = baseUsername + suffix++;
        }

        User user = new User();
        user.setUserId(UUID.randomUUID());
        user.setEmail(email);
        user.setUsername(username);
        user.setPasswordHash(localPasswordEncoder.encode(UUID.randomUUID().toString()));
        user.setFullName(fullName);
        user.setAvatarUrl(avatarUrl);
        user.setStatus(UserStatus.ONLINE);
        user.setActive(true);
        user.setLastSeenAt(Instant.now());
        user.setCreatedAt(Instant.now());
        return userRepository.save(user);
    }
}
