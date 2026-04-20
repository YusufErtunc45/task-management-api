package com.taskmanagement.dto.response;

import com.taskmanagement.entity.Role;
import com.taskmanagement.entity.TaskPriority;
import com.taskmanagement.entity.TaskStatus;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class ResponseDtosTest {

    @Test
    void apiResponse_okFactories_work() {
        ApiResponse<String> ok = ApiResponse.ok("data");
        ApiResponse<String> okMsg = ApiResponse.ok("done", "data");

        assertThat(ok.isSuccess()).isTrue();
        assertThat(ok.getData()).isEqualTo("data");
        assertThat(ok.getTimestamp()).isNotNull();
        assertThat(okMsg.getMessage()).isEqualTo("done");
        assertThat(okMsg.getData()).isEqualTo("data");
    }

    @Test
    void authAndErrorResponse_builders_work() {
        UserResponse user = new UserResponse(1L, "u", "u@x.com", "F", "L", Role.USER, true, null, null);
        AuthResponse auth = AuthResponse.builder()
                .accessToken("a")
                .refreshToken("r")
                .expiresIn(1000L)
                .user(user)
                .build();
        assertThat(auth.getTokenType()).isEqualTo("Bearer");
        assertThat(auth.getUser().username()).isEqualTo("u");

        ErrorResponse err = ErrorResponse.builder()
                .message("bad")
                .errors(Map.of("f", "e"))
                .status(400)
                .build();
        assertThat(err.isSuccess()).isFalse();
        assertThat(err.getStatus()).isEqualTo(400);
    }

    @Test
    @SuppressWarnings("null")
    void paginatedResponse_fromPage_mapsFields() {
        PageImpl<String> page = new PageImpl<>(List.<String>of("a", "b"), PageRequest.of(0, 2), 5);
        PaginatedResponse<String> res = PaginatedResponse.fromPage(page);

        assertThat(res.getContent()).containsExactly("a", "b");
        assertThat(res.getPage()).isEqualTo(0);
        assertThat(res.getSize()).isEqualTo(2);
        assertThat(res.getTotalElements()).isEqualTo(5);
        assertThat(res.getTotalPages()).isEqualTo(3);
        assertThat(res.isFirst()).isTrue();
        assertThat(res.isLast()).isFalse();
        assertThat(res.isEmpty()).isFalse();
    }

    @Test
    void recordResponses_holdData() {
        LocalDateTime now = LocalDateTime.now();
        UserBriefResponse owner = new UserBriefResponse(1L, "owner", "O", "W");
        ProjectBriefResponse pBrief = new ProjectBriefResponse(10L, "P");
        TaskBriefResponse tBrief = new TaskBriefResponse(20L, "T");
        UserBriefResponse assignee = new UserBriefResponse(2L, "assignee", "A", "S");

        ProjectResponse project = new ProjectResponse(10L, "P", "D", owner, 3, 4, true, now, now);
        TaskResponse task = new TaskResponse(20L, "T", "TD", pBrief, assignee, owner,
                TaskPriority.HIGH, TaskStatus.IN_PROGRESS, Set.of("x"), now, 2, now, now);
        CommentResponse comment = new CommentResponse(30L, "C", owner, tBrief, 1, now, now);
        UserResponse user = new UserResponse(1L, "u", "u@x.com", "F", "L", Role.ADMIN, true, now, now);

        assertThat(project.owner().username()).isEqualTo("owner");
        assertThat(task.project().name()).isEqualTo("P");
        assertThat(task.tags()).contains("x");
        assertThat(comment.task().title()).isEqualTo("T");
        assertThat(user.role()).isEqualTo(Role.ADMIN);
    }
}
