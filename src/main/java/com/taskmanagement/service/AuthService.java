package com.taskmanagement.service;

import com.taskmanagement.config.JwtProperties;
import com.taskmanagement.dto.request.ChangePasswordRequest;
import com.taskmanagement.dto.request.LoginRequest;
import com.taskmanagement.dto.request.RegisterRequest;
import com.taskmanagement.dto.response.AuthResponse;
import com.taskmanagement.entity.Role;
import com.taskmanagement.entity.User;
import com.taskmanagement.exception.BadRequestException;
import com.taskmanagement.exception.DuplicateResourceException;
import com.taskmanagement.exception.UnauthorizedException;
import com.taskmanagement.repository.UserRepository;
import com.taskmanagement.security.JwtProvider;
import com.taskmanagement.util.EntityMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Registration, login, token refresh, and password change.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class AuthService {

    private final UserRepository userRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;
    private final JwtProvider jwtProvider;
    private final JwtProperties jwtProperties;

    public AuthResponse register(RegisterRequest request) {
        log.info("Register attempt username={}", request.getUsername());
        if (userRepository.existsByUsername(request.getUsername().trim())) {
            throw new DuplicateResourceException("Username already taken: " + request.getUsername());
        }
        if (userRepository.existsByEmail(request.getEmail().trim())) {
            throw new DuplicateResourceException("Email already registered: " + request.getEmail());
        }
        User u = new User();
        u.setUsername(request.getUsername().trim());
        u.setEmail(request.getEmail().trim());
        u.setPassword(passwordEncoder.encode(request.getPassword()));
        u.setFirstName(request.getFirstName().trim());
        u.setLastName(request.getLastName().trim());
        u.setRole(Role.USER);
        u.setIsActive(true);
        User saved = userRepository.save(u);
        emailService.sendRegistrationEmail(saved, null);
        return buildAuthResponse(saved);
    }

    public AuthResponse login(LoginRequest request) {
        log.info("Login attempt username={}", request.getUsername());
        User user = userRepository.findByUsername(request.getUsername().trim())
                .orElseThrow(() -> {
                    log.warn("Login failed: unknown user {}", request.getUsername());
                    return new UnauthorizedException("Invalid username or password");
                });
        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            log.warn("Login failed: bad password for {}", request.getUsername());
            throw new UnauthorizedException("Invalid username or password");
        }
        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new UnauthorizedException("Account is disabled");
        }
        return buildAuthResponse(user);
    }

    public AuthResponse refreshToken(String refreshToken) {
        if (!jwtProvider.validateRefreshToken(refreshToken)) {
            throw new UnauthorizedException("Invalid or expired refresh token");
        }
        Long userId = jwtProvider.getUserIdFromToken(refreshToken);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("User no longer exists"));
        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new UnauthorizedException("Account is disabled");
        }
        String access = jwtProvider.generateAccessToken(user);
        log.info("Refreshed access token for userId={}", userId);
        return AuthResponse.builder()
                .accessToken(access)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtProperties.accessExpirationMs())
                .user(EntityMapper.toUserResponse(user))
                .build();
    }

    public boolean validateToken(String token) {
        return jwtProvider.validateToken(token);
    }

    public void logout(Long userId) {
        log.info("Logout (stateless): userId={}", userId);
    }

    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("User not found"));
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new UnauthorizedException("Current password is incorrect");
        }
        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new BadRequestException("New password must differ from current password");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        log.info("Password changed for userId={}", userId);
    }

    private AuthResponse buildAuthResponse(User user) {
        return AuthResponse.builder()
                .accessToken(jwtProvider.generateAccessToken(user))
                .refreshToken(jwtProvider.generateRefreshToken(user))
                .tokenType("Bearer")
                .expiresIn(jwtProperties.accessExpirationMs())
                .user(EntityMapper.toUserResponse(user))
                .build();
    }
}
