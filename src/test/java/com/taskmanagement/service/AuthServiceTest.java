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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private EmailService emailService;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private JwtProvider jwtProvider;

    private AuthService authService;
    private JwtProperties jwtProperties;

    private RegisterRequest registerRequest;
    private User savedUser;

    @BeforeEach
    void setUp() {
        jwtProperties = new JwtProperties("aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa", 900000L, 604800000L, "issuer");
        authService = new AuthService(userRepository, emailService, passwordEncoder, jwtProvider, jwtProperties);

        registerRequest = RegisterRequest.builder()
                .username("newuser")
                .email("newuser@example.com")
                .password("Test123!@")
                .firstName("New")
                .lastName("User")
                .build();

        savedUser = new User();
        savedUser.setId(10L);
        savedUser.setUsername("newuser");
        savedUser.setEmail("newuser@example.com");
        savedUser.setPassword("$bcrypt");
        savedUser.setFirstName("New");
        savedUser.setLastName("User");
        savedUser.setRole(Role.USER);
        savedUser.setIsActive(true);
    }

    @Test
    void register_success() {
        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail("newuser@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Test123!@")).thenReturn("$bcrypt");
        when(userRepository.save(any(User.class))).thenReturn(savedUser);
        when(jwtProvider.generateAccessToken(savedUser)).thenReturn("access");
        when(jwtProvider.generateRefreshToken(savedUser)).thenReturn("refresh");
        // uses real jwtProperties

        AuthResponse res = authService.register(registerRequest);

        assertThat(res.getAccessToken()).isEqualTo("access");
        assertThat(res.getRefreshToken()).isEqualTo("refresh");
        assertThat(res.getUser()).isNotNull();
        assertThat(res.getUser().username()).isEqualTo("newuser");

        ArgumentCaptor<User> cap = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(cap.capture());
        assertThat(cap.getValue().getPassword()).isEqualTo("$bcrypt");
        assertThat(cap.getValue().getRole()).isEqualTo(Role.USER);
        verify(emailService).sendRegistrationEmail(eq(savedUser), eq(null));
    }

    @Test
    void register_duplicateUsername_throws() {
        when(userRepository.existsByUsername("newuser")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(registerRequest))
                .isInstanceOf(DuplicateResourceException.class);

        verify(userRepository, never()).save(any());
        verify(emailService, never()).sendRegistrationEmail(any(), any());
    }

    @Test
    void register_duplicateEmail_throws() {
        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail("newuser@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(registerRequest))
                .isInstanceOf(DuplicateResourceException.class);

        verify(userRepository, never()).save(any());
        verify(emailService, never()).sendRegistrationEmail(any(), any());
    }

    @Test
    void login_success() {
        LoginRequest req = LoginRequest.builder().username("jdoe").password("password").build();
        User u = new User();
        u.setId(2L);
        u.setUsername("jdoe");
        u.setEmail("john.doe@example.com");
        u.setPassword("$bcrypt");
        u.setRole(Role.USER);
        u.setIsActive(true);

        when(userRepository.findByUsername("jdoe")).thenReturn(Optional.of(u));
        when(passwordEncoder.matches("password", "$bcrypt")).thenReturn(true);
        when(jwtProvider.generateAccessToken(u)).thenReturn("access");
        when(jwtProvider.generateRefreshToken(u)).thenReturn("refresh");
        // uses real jwtProperties

        AuthResponse res = authService.login(req);

        assertThat(res.getAccessToken()).isEqualTo("access");
        assertThat(res.getUser().username()).isEqualTo("jdoe");
    }

    @Test
    void login_userNotFound_throwsUnauthorized() {
        LoginRequest req = LoginRequest.builder().username("missing").password("x").build();
        when(userRepository.findByUsername("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void login_invalidPassword_throwsUnauthorized() {
        LoginRequest req = LoginRequest.builder().username("jdoe").password("bad").build();
        User u = new User();
        u.setUsername("jdoe");
        u.setPassword("$bcrypt");
        u.setIsActive(true);

        when(userRepository.findByUsername("jdoe")).thenReturn(Optional.of(u));
        when(passwordEncoder.matches("bad", "$bcrypt")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(req))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void refreshToken_success_returnsNewAccessToken() {
        String refresh = "refreshToken";
        when(jwtProvider.validateRefreshToken(refresh)).thenReturn(true);
        when(jwtProvider.getUserIdFromToken(refresh)).thenReturn(2L);
        User u = new User();
        u.setId(2L);
        u.setUsername("jdoe");
        u.setEmail("john.doe@example.com");
        u.setRole(Role.USER);
        u.setIsActive(true);
        when(userRepository.findById(2L)).thenReturn(Optional.of(u));
        when(jwtProvider.generateAccessToken(u)).thenReturn("newAccess");
        // uses real jwtProperties

        AuthResponse res = authService.refreshToken(refresh);

        assertThat(res.getAccessToken()).isEqualTo("newAccess");
        assertThat(res.getRefreshToken()).isEqualTo(refresh);
    }

    @Test
    void refreshToken_invalid_throwsUnauthorized() {
        when(jwtProvider.validateRefreshToken("bad")).thenReturn(false);
        assertThatThrownBy(() -> authService.refreshToken("bad"))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void changePassword_success_updatesHash() {
        ChangePasswordRequest req = ChangePasswordRequest.builder()
                .currentPassword("old")
                .newPassword("New123!@")
                .build();
        User u = new User();
        u.setId(2L);
        u.setPassword("$oldHash");
        when(userRepository.findById(2L)).thenReturn(Optional.of(u));
        when(passwordEncoder.matches("old", "$oldHash")).thenReturn(true);
        when(passwordEncoder.matches("New123!@", "$oldHash")).thenReturn(false);
        when(passwordEncoder.encode("New123!@")).thenReturn("$newHash");

        authService.changePassword(2L, req);

        assertThat(u.getPassword()).isEqualTo("$newHash");
        verify(userRepository).save(u);
    }

    @Test
    void changePassword_sameAsCurrent_throwsBadRequest() {
        ChangePasswordRequest req = ChangePasswordRequest.builder()
                .currentPassword("old")
                .newPassword("old")
                .build();
        User u = new User();
        u.setId(2L);
        u.setPassword("$oldHash");
        when(userRepository.findById(2L)).thenReturn(Optional.of(u));
        when(passwordEncoder.matches("old", "$oldHash")).thenReturn(true);

        // newPassword matches existing hash => same password
        when(passwordEncoder.matches("old", "$oldHash")).thenReturn(true);

        assertThatThrownBy(() -> authService.changePassword(2L, req))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void changePassword_wrongCurrent_throwsUnauthorized() {
        ChangePasswordRequest req = ChangePasswordRequest.builder()
                .currentPassword("wrong")
                .newPassword("New123!@")
                .build();
        User u = new User();
        u.setId(2L);
        u.setPassword("$oldHash");
        when(userRepository.findById(2L)).thenReturn(Optional.of(u));
        when(passwordEncoder.matches("wrong", "$oldHash")).thenReturn(false);

        assertThatThrownBy(() -> authService.changePassword(2L, req))
                .isInstanceOf(UnauthorizedException.class);
    }
}

