package com.taskmanagement.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskmanagement.config.SecurityConfig;
import com.taskmanagement.dto.request.CreateCommentRequest;
import com.taskmanagement.dto.response.CommentResponse;
import com.taskmanagement.dto.response.TaskBriefResponse;
import com.taskmanagement.dto.response.UserBriefResponse;
import com.taskmanagement.security.CustomAccessDeniedHandler;
import com.taskmanagement.security.CustomUserDetailsService;
import com.taskmanagement.security.JwtAuthenticationEntryPoint;
import com.taskmanagement.security.JwtAuthenticationFilter;
import com.taskmanagement.security.JwtProvider;
import com.taskmanagement.security.UserPrincipal;
import com.taskmanagement.service.CommentService;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CommentController.class)
@Import({SecurityConfig.class, JwtAuthenticationFilter.class, JwtAuthenticationEntryPoint.class, CustomAccessDeniedHandler.class})
class CommentControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private CommentService commentService;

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
    void createComment_withAuth_returns201() throws Exception {
        CreateCommentRequest req = CreateCommentRequest.builder().taskId(9L).content("Hello").build();
        CommentResponse resp = new CommentResponse(
                1L, "Hello",
                new UserBriefResponse(2L, "u2", "A", "B"),
                new TaskBriefResponse(9L, "Task"),
                0,
                LocalDateTime.now(),
                LocalDateTime.now()
        );
        when(commentService.addCommentForUser(any(CreateCommentRequest.class), eq(9L), eq(2L), eq(false)))
                .thenReturn(resp);

        mockMvc.perform(post("/api/tasks/9/comments")
                        .with(SecurityMockMvcRequestPostProcessors.user(userPrincipal(2L)))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.id").value(1));

        verify(commentService).addCommentForUser(any(CreateCommentRequest.class), eq(9L), eq(2L), eq(false));
    }

    @Test
    void listComments_withAuth_returns200() throws Exception {
        when(commentService.getCommentsByTaskForUser(eq(9L), eq(2L), eq(false)))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/tasks/9/comments")
                        .with(SecurityMockMvcRequestPostProcessors.user(userPrincipal(2L))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
