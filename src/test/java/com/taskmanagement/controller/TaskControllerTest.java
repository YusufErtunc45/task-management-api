package com.taskmanagement.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskmanagement.config.SecurityConfig;
import com.taskmanagement.dto.request.CreateTaskRequest;
import com.taskmanagement.dto.request.UpdateTaskStatusRequest;
import com.taskmanagement.dto.response.PaginatedResponse;
import com.taskmanagement.dto.response.TaskResponse;
import com.taskmanagement.dto.response.UserBriefResponse;
import com.taskmanagement.entity.TaskPriority;
import com.taskmanagement.entity.TaskStatus;
import com.taskmanagement.security.CustomAccessDeniedHandler;
import com.taskmanagement.security.CustomUserDetailsService;
import com.taskmanagement.security.JwtAuthenticationEntryPoint;
import com.taskmanagement.security.JwtAuthenticationFilter;
import com.taskmanagement.security.JwtProvider;
import com.taskmanagement.security.UserPrincipal;
import com.taskmanagement.service.TaskService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TaskController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtAuthenticationEntryPoint.class, CustomAccessDeniedHandler.class})
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private TaskService taskService;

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
    void createTask_requiresAuth_401WithoutUser() throws Exception {
        CreateTaskRequest req = CreateTaskRequest.builder().title("T").priority(TaskPriority.HIGH).build();
        mockMvc.perform(post("/api/projects/1/tasks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createTask_withUser_returns201() throws Exception {
        CreateTaskRequest req = CreateTaskRequest.builder()
                .title("Task title")
                .description("d")
                .priority(TaskPriority.HIGH)
                .status(TaskStatus.TODO)
                .build();
        TaskResponse resp = new TaskResponse(
                100L, "Task title", "d",
                null, null, null,
                TaskPriority.HIGH, TaskStatus.TODO,
                java.util.Set.of(), null,
                0, null, null
        );
        when(taskService.createTaskInProject(eq(1L), any(CreateTaskRequest.class), eq(2L))).thenReturn(resp);

        mockMvc.perform(post("/api/projects/1/tasks")
                        .with(SecurityMockMvcRequestPostProcessors.user(userPrincipal(2L)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(100))
                .andExpect(jsonPath("$.success").value(true));

        verify(taskService).createTaskInProject(eq(1L), any(CreateTaskRequest.class), eq(2L));
    }

    @Test
    void updateStatus_withUser_returns200() throws Exception {
        UpdateTaskStatusRequest req = UpdateTaskStatusRequest.builder().status(TaskStatus.DONE).build();
        TaskResponse resp = new TaskResponse(
                5L, "t", null,
                null, null, null,
                TaskPriority.MEDIUM, TaskStatus.DONE,
                java.util.Set.of(), null,
                0, null, null
        );
        when(taskService.updateTaskStatusForUser(eq(5L), any(UpdateTaskStatusRequest.class), eq(2L), eq(false)))
                .thenReturn(resp);

        mockMvc.perform(put("/api/tasks/5/status")
                        .with(SecurityMockMvcRequestPostProcessors.user(userPrincipal(2L)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DONE"));
    }

    @Test
    void search_withUser_returnsPaged() throws Exception {
        PaginatedResponse<TaskResponse> paged = PaginatedResponse.<TaskResponse>builder()
                .content(List.of())
                .page(0)
                .size(10)
                .totalElements(0)
                .totalPages(0)
                .first(true)
                .last(true)
                .empty(true)
                .build();
        when(taskService.searchTasksForUser(
                eq("q"), eq(null), eq(null), eq(null), eq(null), eq(null), eq(2L), eq(false), eq(0), eq(10), eq("createdAt,desc")))
                .thenReturn(paged);

        mockMvc.perform(get("/api/tasks/search")
                        .with(SecurityMockMvcRequestPostProcessors.user(userPrincipal(2L)))
                        .queryParam("q", "q"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }
}

