package com.taskmanagement.dto.request;

import com.taskmanagement.entity.Role;
import com.taskmanagement.entity.TaskPriority;
import com.taskmanagement.entity.TaskStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class RequestDtosTest {

    @Test
    void dtoBuilders_andGetters_work() {
        LoginRequest login = LoginRequest.builder().username("u").password("p").build();
        assertThat(login.getUsername()).isEqualTo("u");
        assertThat(login.toString()).contains("username");

        ChangePasswordRequest change = ChangePasswordRequest.builder().currentPassword("old").newPassword("New123!@").build();
        assertThat(change.getCurrentPassword()).isEqualTo("old");

        AssignTaskRequest assign = AssignTaskRequest.builder().userId(2L).build();
        assertThat(assign.getUserId()).isEqualTo(2L);

        UpdateTaskPriorityRequest updPrio = UpdateTaskPriorityRequest.builder().priority(TaskPriority.HIGH).build();
        assertThat(updPrio.getPriority()).isEqualTo(TaskPriority.HIGH);

        UpdateTaskStatusRequest updStatus = UpdateTaskStatusRequest.builder().status(TaskStatus.IN_PROGRESS).build();
        assertThat(updStatus.getStatus()).isEqualTo(TaskStatus.IN_PROGRESS);

        CreateProjectRequest createProject = CreateProjectRequest.builder().name("Project").description("desc").build();
        assertThat(createProject.getName()).isEqualTo("Project");

        UpdateProjectRequest updateProject = UpdateProjectRequest.builder().name("Updated").description("d").isActive(false).build();
        assertThat(updateProject.getIsActive()).isFalse();

        CreateCommentRequest createComment = CreateCommentRequest.builder().taskId(11L).content("hello").build();
        assertThat(createComment.getTaskId()).isEqualTo(11L);

        UpdateCommentRequest updateComment = UpdateCommentRequest.builder().content("new").build();
        assertThat(updateComment.getContent()).isEqualTo("new");

        RefreshTokenRequest refresh = RefreshTokenRequest.builder().refreshToken("r").build();
        assertThat(refresh.getRefreshToken()).isEqualTo("r");

        CreateTaskRequest createTask = CreateTaskRequest.builder()
                .projectId(10L)
                .title("Task")
                .description("desc")
                .priority(TaskPriority.MEDIUM)
                .status(TaskStatus.TODO)
                .assignedToId(3L)
                .dueDate(LocalDateTime.now().plusDays(1))
                .tags(Set.of("a", "b"))
                .build();
        assertThat(createTask.getProjectId()).isEqualTo(10L);
        assertThat(createTask.getTags()).contains("a");

        UpdateTaskRequest updateTask = UpdateTaskRequest.builder()
                .title("T2")
                .description("d2")
                .priority(TaskPriority.LOW)
                .status(TaskStatus.DONE)
                .assignedToId(5L)
                .dueDate(LocalDateTime.now().plusDays(2))
                .build();
        assertThat(updateTask.getAssignedToId()).isEqualTo(5L);

        RegisterRequest register = RegisterRequest.builder()
                .username("john")
                .email("john@example.com")
                .password("Strong123!@")
                .firstName("John")
                .lastName("Doe")
                .build();
        assertThat(register.getEmail()).isEqualTo("john@example.com");

        UpdateUserRequest updateUser = UpdateUserRequest.builder()
                .firstName("Jane")
                .lastName("Doe")
                .email("jane@example.com")
                .currentPassword("old")
                .newPassword("Strong123!@")
                .build();
        assertThat(updateUser.getFirstName()).isEqualTo("Jane");

        UpdateUserRoleRequest roleReq = UpdateUserRoleRequest.builder().role(Role.ADMIN).build();
        assertThat(roleReq.getRole()).isEqualTo(Role.ADMIN);
    }

    @Test
    void dtoNoArgs_andSetters_work() {
        LoginRequest login = new LoginRequest();
        login.setUsername("u1");
        login.setPassword("p1");
        assertThat(login.getPassword()).isEqualTo("p1");

        UpdateProjectRequest req = new UpdateProjectRequest();
        req.setName("X");
        req.setDescription("Y");
        req.setIsActive(true);
        assertThat(req.getName()).isEqualTo("X");
    }

    @Test
    void dtoAllArgs_andEquality_work() {
        LoginRequest a = new LoginRequest("u", "p");
        LoginRequest b = new LoginRequest("u", "p");
        assertThat(a).isEqualTo(b);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
    }
}
