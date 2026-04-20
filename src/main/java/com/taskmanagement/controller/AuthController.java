package com.taskmanagement.controller;

import com.taskmanagement.dto.request.ChangePasswordRequest;
import com.taskmanagement.dto.request.LoginRequest;
import com.taskmanagement.dto.request.RefreshTokenRequest;
import com.taskmanagement.dto.request.RegisterRequest;
import com.taskmanagement.dto.response.ApiResponse;
import com.taskmanagement.dto.response.AuthResponse;
import com.taskmanagement.dto.response.UserResponse;
import com.taskmanagement.security.UserPrincipal;
import com.taskmanagement.service.AuthService;
import com.taskmanagement.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

/**
 * Registration, login, JWT refresh, profile, password change, and logout (stateless).
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse tokens = authService.register(request);
        ApiResponse<AuthResponse> body = ApiResponse.<AuthResponse>builder()
                .success(true)
                .message("User registered successfully")
                .data(tokens)
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.status(HttpStatus.CREATED).body(body);
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse tokens = authService.login(request);
        ApiResponse<AuthResponse> body = ApiResponse.<AuthResponse>builder()
                .success(true)
                .message("Login successful")
                .data(tokens)
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.ok(body);
    }

    @PostMapping("/refresh")
    public ResponseEntity<ApiResponse<AuthResponse>> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        AuthResponse tokens = authService.refreshToken(request.getRefreshToken());
        ApiResponse<AuthResponse> body = ApiResponse.<AuthResponse>builder()
                .success(true)
                .message("Token refreshed")
                .data(tokens)
                .timestamp(LocalDateTime.now())
                .build();
        return ResponseEntity.ok(body);
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> me(@AuthenticationPrincipal UserPrincipal principal) {
        UserResponse user = userService.getUserById(principal.getUserId());
        return ResponseEntity.ok(ApiResponse.<UserResponse>builder()
                .success(true)
                .message("Current user")
                .data(user)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @PostMapping("/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(principal.getUserId(), request);
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .success(true)
                .message("Password changed successfully")
                .data(null)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Void>> logout(@AuthenticationPrincipal UserPrincipal principal) {
        authService.logout(principal.getUserId());
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .success(true)
                .message("Logged out")
                .data(null)
                .timestamp(LocalDateTime.now())
                .build());
    }
}
