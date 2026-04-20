package com.taskmanagement.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskmanagement.config.SecurityConfig;
import com.taskmanagement.dto.request.LoginRequest;
import com.taskmanagement.dto.request.RefreshTokenRequest;
import com.taskmanagement.dto.request.RegisterRequest;
import com.taskmanagement.dto.response.AuthResponse;
import com.taskmanagement.dto.response.UserResponse;
import com.taskmanagement.entity.Role;
import com.taskmanagement.security.CustomAccessDeniedHandler;
import com.taskmanagement.security.CustomUserDetailsService;
import com.taskmanagement.security.JwtAuthenticationEntryPoint;
import com.taskmanagement.security.JwtAuthenticationFilter;
import com.taskmanagement.security.JwtProvider;
import com.taskmanagement.security.UserPrincipal;
import com.taskmanagement.service.AuthService;
import com.taskmanagement.service.UserService;
import com.taskmanagement.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AuthController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtAuthenticationEntryPoint.class, CustomAccessDeniedHandler.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AuthService authService;
    @MockBean
    private UserService userService;
    @MockBean
    private UserRepository userRepository;

    // Needed for JwtAuthenticationFilter wiring
    @MockBean
    private JwtProvider jwtProvider;
    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void register_isPublic_returns201() throws Exception {
        when(userRepository.existsByUsername("newuser")).thenReturn(false);
        when(userRepository.existsByEmail("newuser@example.com")).thenReturn(false);

        RegisterRequest req = RegisterRequest.builder()
                .username("newuser")
                .email("newuser@example.com")
                .password("Test123!@")
                .firstName("New")
                .lastName("User")
                .build();
        AuthResponse tokens = AuthResponse.builder().accessToken("a").refreshToken("r").expiresIn(900000L).build();
        when(authService.register(any(RegisterRequest.class))).thenReturn(tokens);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.accessToken").value("a"));
    }

    @Test
    void login_isPublic_returns200() throws Exception {
        LoginRequest req = LoginRequest.builder().username("jdoe").password("password").build();
        AuthResponse tokens = AuthResponse.builder().accessToken("a").refreshToken("r").expiresIn(900000L).build();
        when(authService.login(any(LoginRequest.class))).thenReturn(tokens);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.refreshToken").value("r"));
    }

    @Test
    void refresh_isPublic_returns200() throws Exception {
        RefreshTokenRequest req = RefreshTokenRequest.builder().refreshToken("refresh").build();
        AuthResponse tokens = AuthResponse.builder().accessToken("newAccess").refreshToken("refresh").expiresIn(900000L).build();
        when(authService.refreshToken("refresh")).thenReturn(tokens);

        mockMvc.perform(post("/api/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.accessToken").value("newAccess"));
    }

    @Test
    void me_withoutAuth_returns401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void me_withAuth_returnsUser() throws Exception {
        UserResponse u = new UserResponse(2L, "jdoe", "john.doe@example.com", "John", "Doe",
                Role.USER, true, null, null);
        when(userService.getUserById(2L)).thenReturn(u);

        UserPrincipal principal = new UserPrincipal(
                2L, "jdoe", "john.doe@example.com", "x", true,
                java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_USER"))
        );

        mockMvc.perform(get("/api/auth/me")
                        .with(SecurityMockMvcRequestPostProcessors.user(principal)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("jdoe"));

        verify(userService).getUserById(2L);
    }
}

