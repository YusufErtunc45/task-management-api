package com.taskmanagement.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskmanagement.config.SecurityConfig;
import com.taskmanagement.dto.request.CreateProjectRequest;
import com.taskmanagement.dto.response.PaginatedResponse;
import com.taskmanagement.dto.response.ProjectResponse;
import com.taskmanagement.dto.response.UserBriefResponse;
import com.taskmanagement.security.CustomAccessDeniedHandler;
import com.taskmanagement.security.CustomUserDetailsService;
import com.taskmanagement.security.JwtAuthenticationEntryPoint;
import com.taskmanagement.security.JwtAuthenticationFilter;
import com.taskmanagement.security.JwtProvider;
import com.taskmanagement.security.UserPrincipal;
import com.taskmanagement.service.ExportService;
import com.taskmanagement.service.ProjectService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ProjectController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtAuthenticationEntryPoint.class, CustomAccessDeniedHandler.class})
class ProjectControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ProjectService projectService;
    @MockBean
    private ExportService exportService;

    @MockBean
    private JwtProvider jwtProvider;
    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    private static UserPrincipal userPrincipal(long id) {
        return new UserPrincipal(
                id, "u" + id, "u" + id + "@x.local", "x", true,
                List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority("ROLE_USER"))
        );
    }

    @Test
    void create_withAuth_returns201() throws Exception {
        CreateProjectRequest req = CreateProjectRequest.builder().name("Proj").description("D").build();
        ProjectResponse resp = new ProjectResponse(
                10L, "P", "D",
                new UserBriefResponse(2L, "u2", "A", "B"),
                0, 0, true, null, null
        );
        when(projectService.createProject(any(CreateProjectRequest.class), eq(2L))).thenReturn(resp);

        mockMvc.perform(post("/api/projects")
                        .with(SecurityMockMvcRequestPostProcessors.user(userPrincipal(2L)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(10));

        verify(projectService).createProject(any(CreateProjectRequest.class), eq(2L));
    }

    @Test
    void listMine_withAuth_returnsPaged() throws Exception {
        PaginatedResponse<ProjectResponse> paged = PaginatedResponse.<ProjectResponse>builder()
                .content(List.of())
                .page(0)
                .size(10)
                .totalElements(0)
                .totalPages(0)
                .first(true)
                .last(true)
                .empty(true)
                .build();
        when(projectService.getProjectsForUserPage(eq(2L), eq(null), eq(0), eq(10), eq("createdAt,desc"))).thenReturn(paged);

        mockMvc.perform(get("/api/projects")
                        .with(SecurityMockMvcRequestPostProcessors.user(userPrincipal(2L))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }
}

