package com.taskmanagement.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskmanagement.config.SecurityConfig;
import com.taskmanagement.dto.request.UpdateUserRequest;
import com.taskmanagement.dto.request.UpdateUserRoleRequest;
import com.taskmanagement.dto.response.PaginatedResponse;
import com.taskmanagement.dto.response.UserResponse;
import com.taskmanagement.entity.Role;
import com.taskmanagement.security.CustomAccessDeniedHandler;
import com.taskmanagement.security.CustomUserDetailsService;
import com.taskmanagement.security.JwtAuthenticationEntryPoint;
import com.taskmanagement.security.JwtAuthenticationFilter;
import com.taskmanagement.security.JwtProvider;
import com.taskmanagement.security.UserPrincipal;
import com.taskmanagement.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = UserController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtAuthenticationEntryPoint.class, CustomAccessDeniedHandler.class})
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserService userService;

    @MockBean
    private JwtProvider jwtProvider;
    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    private static UserPrincipal user(long id, String role) {
        return new UserPrincipal(
                id, "u" + id, "u" + id + "@x.local", "x", true,
                List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority(role))
        );
    }

    @Test
    void getById_requiresAuth_401WithoutUser() throws Exception {
        mockMvc.perform(get("/api/users/2"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getById_withUser_returns200() throws Exception {
        UserResponse resp = new UserResponse(2L, "jdoe", "john.doe@example.com", "John", "Doe", Role.USER, true, null, null);
        when(userService.getUserByIdForViewer(eq(2L), eq(2L), eq(false))).thenReturn(resp);

        mockMvc.perform(get("/api/users/2")
                        .with(SecurityMockMvcRequestPostProcessors.user(user(2L, "ROLE_USER"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.username").value("jdoe"));
    }

    @Test
    void list_requiresAdmin_403ForUser() throws Exception {
        mockMvc.perform(get("/api/users")
                        .with(SecurityMockMvcRequestPostProcessors.user(user(2L, "ROLE_USER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void list_asAdmin_returnsPaged() throws Exception {
        PaginatedResponse<UserResponse> paged = PaginatedResponse.<UserResponse>builder()
                .content(List.of())
                .page(0)
                .size(10)
                .totalElements(0)
                .totalPages(0)
                .first(true)
                .last(true)
                .empty(true)
                .build();
        when(userService.listUsersFiltered(eq(null), eq(null), eq(0), eq(10), eq("username,asc"))).thenReturn(paged);

        mockMvc.perform(get("/api/users")
                        .with(SecurityMockMvcRequestPostProcessors.user(user(1L, "ROLE_ADMIN"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }

    @Test
    void update_withUser_callsService() throws Exception {
        UpdateUserRequest req = UpdateUserRequest.builder().firstName("Al").build();
        UserResponse resp = new UserResponse(2L, "jdoe", "john.doe@example.com", "Al", "Doe", Role.USER, true, null, null);
        when(userService.updateUserProfileForActor(eq(2L), any(UpdateUserRequest.class), eq(2L), eq(false))).thenReturn(resp);

        mockMvc.perform(put("/api/users/2")
                        .with(SecurityMockMvcRequestPostProcessors.user(user(2L, "ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.firstName").value("Al"));

        verify(userService).updateUserProfileForActor(eq(2L), any(UpdateUserRequest.class), eq(2L), eq(false));
    }

    @Test
    void updateRole_requiresAdmin() throws Exception {
        UpdateUserRoleRequest req = UpdateUserRoleRequest.builder().role(Role.ADMIN).build();
        mockMvc.perform(put("/api/users/2/role")
                        .with(SecurityMockMvcRequestPostProcessors.user(user(2L, "ROLE_USER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isForbidden());
    }
}

