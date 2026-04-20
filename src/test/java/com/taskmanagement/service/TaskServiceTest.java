package com.taskmanagement.service;

import com.taskmanagement.dto.request.CreateTaskRequest;
import com.taskmanagement.dto.request.UpdateTaskPriorityRequest;
import com.taskmanagement.dto.request.UpdateTaskRequest;
import com.taskmanagement.dto.request.UpdateTaskStatusRequest;
import com.taskmanagement.dto.response.PaginatedResponse;
import com.taskmanagement.dto.response.TaskResponse;
import com.taskmanagement.entity.Project;
import com.taskmanagement.entity.Task;
import com.taskmanagement.entity.TaskPriority;
import com.taskmanagement.entity.TaskStatus;
import com.taskmanagement.entity.User;
import com.taskmanagement.exception.BadRequestException;
import com.taskmanagement.exception.OperationNotAllowedException;
import com.taskmanagement.exception.ResourceNotFoundException;
import com.taskmanagement.repository.ProjectRepository;
import com.taskmanagement.repository.TaskRepository;
import com.taskmanagement.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;
    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private EmailService emailService;

    @InjectMocks
    private TaskService taskService;

    private Project project;
    private User owner;
    private User member;
    private User other;

    @BeforeEach
    void setUp() {
        owner = new User();
        owner.setId(1L);
        owner.setUsername("owner");

        member = new User();
        member.setId(2L);
        member.setUsername("member");

        other = new User();
        other.setId(99L);
        other.setUsername("other");

        project = new Project();
        project.setId(10L);
        project.setOwner(owner);
        project.setMembers(List.of(member));
        project.setIsActive(true);
    }

    @Test
    void createTaskInProject_requiresMembership() {
        CreateTaskRequest req = CreateTaskRequest.builder()
                .title("My task")
                .description("desc")
                .priority(TaskPriority.HIGH)
                .status(TaskStatus.TODO)
                .build();

        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));

        assertThatThrownBy(() -> taskService.createTaskInProject(10L, req, other.getId()))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void createTaskInProject_success_setsProjectAndSaves() {
        CreateTaskRequest req = CreateTaskRequest.builder()
                .title("  My task  ")
                .description("desc")
                .priority(TaskPriority.HIGH)
                .status(null) // defaults to TODO
                .tags(Set.of(" a ", "b"))
                .build();

        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> {
            Task t = inv.getArgument(0);
            t.setId(123L);
            return t;
        });

        TaskResponse res = taskService.createTaskInProject(10L, req, 1L);

        assertThat(res.id()).isEqualTo(123L);
        assertThat(res.title()).isEqualTo("My task");
        assertThat(res.status()).isEqualTo(TaskStatus.TODO);
    }

    @Test
    void createTask_dueDatePast_throwsBadRequest() {
        CreateTaskRequest req = CreateTaskRequest.builder()
                .projectId(10L)
                .title("My task")
                .priority(TaskPriority.MEDIUM)
                .dueDate(LocalDateTime.now().minusDays(1))
                .build();
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));

        assertThatThrownBy(() -> taskService.createTask(req, 1L))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void getTaskByIdForUser_requiresVisibility() {
        Task task = new Task();
        task.setId(5L);
        task.setProject(project);
        task.setCreator(owner);
        task.setAssignedTo(null);
        when(taskRepository.findById(5L)).thenReturn(Optional.of(task));
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));

        assertThatThrownBy(() -> taskService.getTaskByIdForUser(5L, other.getId(), false))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void updateTaskStatus_doneCannotReopen() {
        Task task = new Task();
        task.setId(5L);
        task.setProject(project);
        task.setCreator(owner);
        task.setStatus(TaskStatus.DONE);
        when(taskRepository.findById(5L)).thenReturn(Optional.of(task));

        UpdateTaskRequest req = UpdateTaskRequest.builder().status(TaskStatus.TODO).build();
        assertThatThrownBy(() -> taskService.updateTaskForUser(5L, req, owner.getId(), false))
                .isInstanceOf(OperationNotAllowedException.class);
    }

    @Test
    void updateTaskForUser_creatorCanUpdateTitle() {
        Task task = new Task();
        task.setId(5L);
        task.setProject(project);
        task.setCreator(owner);
        task.setStatus(TaskStatus.TODO);
        task.setTitle("Old");
        task.setPriority(TaskPriority.MEDIUM);
        when(taskRepository.findById(5L)).thenReturn(Optional.of(task));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateTaskRequest req = UpdateTaskRequest.builder().title(" New ").build();
        TaskResponse res = taskService.updateTaskForUser(5L, req, owner.getId(), false);

        assertThat(res.title()).isEqualTo("New");
    }

    @Test
    void deleteTaskForUser_nonCreatorNonAdmin_denied() {
        Task task = new Task();
        task.setId(5L);
        task.setProject(project);
        task.setCreator(owner);
        when(taskRepository.findById(5L)).thenReturn(Optional.of(task));

        assertThatThrownBy(() -> taskService.deleteTaskForUser(5L, member.getId(), false))
                .isInstanceOf(AccessDeniedException.class);

        verify(taskRepository, never()).softDeleteById(any());
    }

    @Test
    void deleteTaskForUser_creator_softDeletes() {
        Task task = new Task();
        task.setId(5L);
        task.setProject(project);
        task.setCreator(owner);
        when(taskRepository.findById(5L)).thenReturn(Optional.of(task));
        when(taskRepository.softDeleteById(5L)).thenReturn(1);

        taskService.deleteTaskForUser(5L, owner.getId(), false);

        verify(taskRepository).softDeleteById(5L);
    }

    @Test
    void restoreSoftDeletedTask_notFound_throws() {
        when(taskRepository.restoreSoftDeletedById(5L)).thenReturn(0);
        assertThatThrownBy(() -> taskService.restoreSoftDeletedTask(5L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void restoreSoftDeletedTask_success_readsBack() {
        when(taskRepository.restoreSoftDeletedById(5L)).thenReturn(1);
        Task task = new Task();
        task.setId(5L);
        task.setProject(project);
        task.setCreator(owner);
        task.setTitle("T");
        task.setPriority(TaskPriority.MEDIUM);
        task.setStatus(TaskStatus.TODO);
        when(taskRepository.findById(5L)).thenReturn(Optional.of(task));

        TaskResponse res = taskService.restoreSoftDeletedTask(5L);
        assertThat(res.id()).isEqualTo(5L);
    }

    @Test
    void assignTaskToUser_sendsEmail() {
        Task task = new Task();
        task.setId(7L);
        task.setProject(project);
        task.setCreator(owner);
        task.setTitle("X");
        task.setPriority(TaskPriority.MEDIUM);
        task.setStatus(TaskStatus.TODO);
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task));
        when(userRepository.findById(2L)).thenReturn(Optional.of(member));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        TaskResponse res = taskService.assignTaskToUser(7L, 2L);

        assertThat(res.assignedTo()).isNotNull();
        assertThat(res.assignedTo().id()).isEqualTo(2L);
        verify(emailService).sendTaskAssignmentEmail(eq(task), eq(member));
    }

    @Test
    void searchTasksForUser_adminUsesSearchAll() {
        Page<Task> page = new PageImpl<>(List.of(), PageRequest.of(0, 10), 0);
        when(taskRepository.searchAll(eq("q"), eq(null), eq(null), eq(null), eq(null), eq(null), any(Pageable.class)))
                .thenReturn(page);

        PaginatedResponse<TaskResponse> res = taskService.searchTasksForUser(
                "q", null, null, null, null, null, 1L, true, 0, 10, "createdAt,desc");

        assertThat(res.getTotalElements()).isZero();
        verify(taskRepository).searchAll(eq("q"), eq(null), eq(null), eq(null), eq(null), eq(null), any(Pageable.class));
    }

    @Test
    void getTasksAssignedToUserForViewer_nonAdminOtherUser_denied() {
        when(userRepository.existsById(2L)).thenReturn(true);
        assertThatThrownBy(() -> taskService.getTasksAssignedToUserForViewer(
                2L, 1L, false, null, null, null, null, 0, 10, "createdAt,desc"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void createTaskInProject_bodyProjectIdMismatch_throwsBadRequest() {
        CreateTaskRequest req = CreateTaskRequest.builder()
                .projectId(99L)
                .title("t")
                .priority(TaskPriority.MEDIUM)
                .build();
        assertThatThrownBy(() -> taskService.createTaskInProject(10L, req, 1L))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void createTask_nullRequest_throws() {
        assertThatThrownBy(() -> taskService.createTask(null, 1L))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getTaskByIdForUser_memberViaProject_returnsTask() {
        Task task = new Task();
        task.setId(5L);
        task.setTitle("T");
        task.setProject(project);
        task.setCreator(owner);
        task.setAssignedTo(null);
        task.setPriority(TaskPriority.MEDIUM);
        task.setStatus(TaskStatus.TODO);
        when(taskRepository.findById(5L)).thenReturn(Optional.of(task));
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));

        TaskResponse res = taskService.getTaskByIdForUser(5L, member.getId(), false);

        assertThat(res.id()).isEqualTo(5L);
    }

    @Test
    void getTaskByIdForUser_assignee_returnsTask() {
        Task task = new Task();
        task.setId(5L);
        task.setTitle("T");
        task.setProject(project);
        task.setCreator(owner);
        task.setAssignedTo(member);
        task.setPriority(TaskPriority.MEDIUM);
        task.setStatus(TaskStatus.TODO);
        when(taskRepository.findById(5L)).thenReturn(Optional.of(task));

        TaskResponse res = taskService.getTaskByIdForUser(5L, member.getId(), false);

        assertThat(res.id()).isEqualTo(5L);
    }

    @Test
    void getTaskByIdForUser_admin_returnsWithoutMembership() {
        Task task = new Task();
        task.setId(5L);
        task.setTitle("T");
        task.setProject(project);
        task.setCreator(owner);
        task.setPriority(TaskPriority.MEDIUM);
        task.setStatus(TaskStatus.TODO);
        when(taskRepository.findById(5L)).thenReturn(Optional.of(task));

        TaskResponse res = taskService.getTaskByIdForUser(5L, other.getId(), true);

        assertThat(res.id()).isEqualTo(5L);
    }

    @Test
    void getTasksByProjectId_projectMissing_throws() {
        when(projectRepository.existsById(10L)).thenReturn(false);
        assertThatThrownBy(() -> taskService.getTasksByProjectId(10L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getTasksByProjectId_success() {
        Task task = new Task();
        task.setId(1L);
        task.setTitle("A");
        task.setProject(project);
        task.setCreator(owner);
        task.setPriority(TaskPriority.LOW);
        task.setStatus(TaskStatus.TODO);
        when(projectRepository.existsById(10L)).thenReturn(true);
        when(taskRepository.findByProjectIdOrderByPriorityDescDueDateAsc(10L)).thenReturn(List.of(task));

        List<TaskResponse> list = taskService.getTasksByProjectId(10L);

        assertThat(list).hasSize(1);
    }

    @Test
    void getTasksByProjectForUser_member_returnsPage() {
        Task task = new Task();
        task.setId(3L);
        task.setTitle("X");
        task.setProject(project);
        task.setCreator(owner);
        task.setPriority(TaskPriority.MEDIUM);
        task.setStatus(TaskStatus.TODO);
        when(projectRepository.existsById(10L)).thenReturn(true);
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        Page<Task> page = new PageImpl<>(List.of(task), PageRequest.of(0, 10), 1);
        when(taskRepository.findByProjectWithFilters(eq(10L), isNull(), isNull(), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(page);

        PaginatedResponse<TaskResponse> res = taskService.getTasksByProjectForUser(
                10L, member.getId(), false, null, null, null, null, 0, 10, "createdAt,desc");

        assertThat(res.getTotalElements()).isEqualTo(1);
    }

    @Test
    void searchTasksForUser_nonUser_callsSearchVisibleToUser() {
        Page<Task> page = new PageImpl<>(List.of(), PageRequest.of(0, 10), 0);
        when(taskRepository.searchVisibleToUser(eq(2L), eq("kw"), isNull(), isNull(), isNull(), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(page);

        PaginatedResponse<TaskResponse> res = taskService.searchTasksForUser(
                "kw", null, null, null, null, null, 2L, false, 0, 10, "createdAt,desc");

        assertThat(res.getTotalElements()).isZero();
        verify(taskRepository).searchVisibleToUser(eq(2L), eq("kw"), isNull(), isNull(), isNull(), isNull(), isNull(), any(Pageable.class));
    }

    @Test
    void getTasksAssignedToUserForViewer_self_success() {
        when(userRepository.existsById(2L)).thenReturn(true);
        Page<Task> page = new PageImpl<>(List.of(), PageRequest.of(0, 10), 0);
        when(taskRepository.findAssignedToUserFiltered(eq(2L), isNull(), isNull(), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(page);

        PaginatedResponse<TaskResponse> res = taskService.getTasksAssignedToUserForViewer(
                2L, 2L, false, null, null, null, null, 0, 10, "createdAt,desc");

        assertThat(res.getTotalElements()).isZero();
    }

    @Test
    void getTasksByAssignedUser_missingUser_throws() {
        when(userRepository.existsById(2L)).thenReturn(false);
        assertThatThrownBy(() -> taskService.getTasksByAssignedUser(2L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getTasksByAssignedUser_success() {
        Task task = new Task();
        task.setId(1L);
        task.setTitle("Mine");
        task.setProject(project);
        task.setCreator(member);
        task.setAssignedTo(member);
        task.setPriority(TaskPriority.MEDIUM);
        task.setStatus(TaskStatus.TODO);
        when(userRepository.existsById(2L)).thenReturn(true);
        when(taskRepository.findByAssignedToId(2L)).thenReturn(List.of(task));

        List<TaskResponse> list = taskService.getTasksByAssignedUser(2L);

        assertThat(list).hasSize(1);
    }

    @Test
    void updateTaskStatusForUser_creator_success() {
        Task task = new Task();
        task.setId(5L);
        task.setProject(project);
        task.setCreator(owner);
        task.setStatus(TaskStatus.TODO);
        task.setPriority(TaskPriority.MEDIUM);
        when(taskRepository.findById(5L)).thenReturn(Optional.of(task));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateTaskStatusRequest req = UpdateTaskStatusRequest.builder().status(TaskStatus.IN_PROGRESS).build();
        TaskResponse res = taskService.updateTaskStatusForUser(5L, req, owner.getId(), false);

        assertThat(res.status()).isEqualTo(TaskStatus.IN_PROGRESS);
    }

    @Test
    void updateTaskPriorityForUser_creator_success() {
        Task task = new Task();
        task.setId(5L);
        task.setProject(project);
        task.setCreator(owner);
        task.setStatus(TaskStatus.TODO);
        task.setPriority(TaskPriority.MEDIUM);
        when(taskRepository.findById(5L)).thenReturn(Optional.of(task));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateTaskPriorityRequest req = UpdateTaskPriorityRequest.builder().priority(TaskPriority.HIGH).build();
        TaskResponse res = taskService.updateTaskPriorityForUser(5L, req, owner.getId(), false);

        assertThat(res.priority()).isEqualTo(TaskPriority.HIGH);
    }

    @Test
    void updateTaskForUser_assigneeCanUpdate() {
        Task task = new Task();
        task.setId(5L);
        task.setProject(project);
        task.setCreator(owner);
        task.setAssignedTo(member);
        task.setStatus(TaskStatus.TODO);
        task.setPriority(TaskPriority.MEDIUM);
        task.setTitle("Old");
        when(taskRepository.findById(5L)).thenReturn(Optional.of(task));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateTaskRequest req = UpdateTaskRequest.builder().description("from assignee").build();
        TaskResponse res = taskService.updateTaskForUser(5L, req, member.getId(), false);

        assertThat(res.id()).isEqualTo(5L);
    }

    @Test
    void assignTaskForUser_owner_success() {
        Task task = new Task();
        task.setId(7L);
        task.setProject(project);
        task.setCreator(owner);
        task.setTitle("T");
        task.setPriority(TaskPriority.MEDIUM);
        task.setStatus(TaskStatus.TODO);
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task));
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(userRepository.findById(2L)).thenReturn(Optional.of(member));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        TaskResponse res = taskService.assignTaskForUser(7L, 2L, owner.getId(), false);

        assertThat(res.assignedTo().id()).isEqualTo(2L);
        verify(emailService).sendTaskAssignmentEmail(any(Task.class), eq(member));
    }

    @Test
    void assignTaskForUser_nonMemberDenied() {
        Task task = new Task();
        task.setId(7L);
        task.setProject(project);
        task.setCreator(owner);
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task));
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));

        assertThatThrownBy(() -> taskService.assignTaskForUser(7L, 2L, other.getId(), false))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void unassignTask_success() {
        Task task = new Task();
        task.setId(7L);
        task.setProject(project);
        task.setCreator(owner);
        task.setAssignedTo(member);
        task.setTitle("T");
        task.setPriority(TaskPriority.MEDIUM);
        task.setStatus(TaskStatus.TODO);
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        TaskResponse res = taskService.unassignTask(7L);

        assertThat(res.assignedTo()).isNull();
    }

    @Test
    void addTagToTask_success() {
        Task task = new Task();
        task.setId(7L);
        task.setProject(project);
        task.setCreator(owner);
        task.setTags(new HashSet<>());
        task.setTitle("T");
        task.setPriority(TaskPriority.MEDIUM);
        task.setStatus(TaskStatus.TODO);
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        TaskResponse res = taskService.addTagToTask(7L, "  urgent ");

        assertThat(res.id()).isEqualTo(7L);
    }

    @Test
    void addTagToTask_blank_throws() {
        assertThatThrownBy(() -> taskService.addTagToTask(7L, "   "))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void addTagToTask_maxTags_throws() {
        Task task = new Task();
        task.setId(7L);
        task.setProject(project);
        task.setCreator(owner);
        task.setTags(new HashSet<>(Set.of("a", "b", "c", "d", "e")));
        task.setTitle("T");
        task.setPriority(TaskPriority.MEDIUM);
        task.setStatus(TaskStatus.TODO);
        when(taskRepository.findById(7L)).thenReturn(Optional.of(task));

        assertThatThrownBy(() -> taskService.addTagToTask(7L, "f"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void getTasksByStatus_null_throws() {
        assertThatThrownBy(() -> taskService.getTasksByStatus(null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void getTasksByStatus_success() {
        Task task = new Task();
        task.setId(1L);
        task.setTitle("T");
        task.setProject(project);
        task.setCreator(owner);
        task.setStatus(TaskStatus.TODO);
        task.setPriority(TaskPriority.MEDIUM);
        when(taskRepository.findByStatus(TaskStatus.TODO)).thenReturn(List.of(task));

        List<TaskResponse> list = taskService.getTasksByStatus(TaskStatus.TODO);

        assertThat(list).hasSize(1);
    }

    @Test
    void getTasksByDueDate_invalidRange_throws() {
        LocalDateTime a = LocalDateTime.now().plusDays(5);
        LocalDateTime b = LocalDateTime.now().plusDays(1);
        assertThatThrownBy(() -> taskService.getTasksByDueDate(a, b))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void getTasksByDueDate_success() {
        LocalDateTime start = LocalDateTime.now();
        LocalDateTime end = start.plusDays(7);
        when(taskRepository.findByDueDateBetween(start, end)).thenReturn(List.of());

        List<TaskResponse> list = taskService.getTasksByDueDate(start, end);

        assertThat(list).isEmpty();
    }

    @Test
    void searchTasks_blank_returnsEmpty() {
        List<TaskResponse> list = taskService.searchTasks("  ");
        assertThat(list).isEmpty();
        verify(taskRepository, never()).searchByKeyword(any());
    }

    @Test
    void searchTasks_withKeyword() {
        Task task = new Task();
        task.setId(1L);
        task.setTitle("Find me");
        task.setProject(project);
        task.setCreator(owner);
        task.setPriority(TaskPriority.MEDIUM);
        task.setStatus(TaskStatus.TODO);
        when(taskRepository.searchByKeyword("find")).thenReturn(List.of(task));

        List<TaskResponse> list = taskService.searchTasks(" find ");

        assertThat(list).hasSize(1);
    }

    @Test
    void getTasksByPriority_success() {
        Task task = new Task();
        task.setId(1L);
        task.setTitle("T");
        task.setProject(project);
        task.setCreator(owner);
        task.setPriority(TaskPriority.HIGH);
        task.setStatus(TaskStatus.TODO);
        when(taskRepository.findByPriority(TaskPriority.HIGH)).thenReturn(List.of(task));

        List<TaskResponse> list = taskService.getTasksByPriority(TaskPriority.HIGH);

        assertThat(list).hasSize(1);
    }

    @Test
    void deleteTaskForUser_admin_softDeletes() {
        Task task = new Task();
        task.setId(5L);
        task.setProject(project);
        task.setCreator(owner);
        when(taskRepository.findById(5L)).thenReturn(Optional.of(task));
        when(taskRepository.softDeleteById(5L)).thenReturn(1);

        taskService.deleteTaskForUser(5L, other.getId(), true);

        verify(taskRepository).softDeleteById(5L);
    }

    @Test
    void createTask_withAssignee_setsAssignee() {
        CreateTaskRequest req = CreateTaskRequest.builder()
                .projectId(10L)
                .title("With assignee")
                .priority(TaskPriority.MEDIUM)
                .assignedToId(2L)
                .dueDate(LocalDateTime.now().plusDays(2))
                .build();
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(userRepository.findById(2L)).thenReturn(Optional.of(member));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> {
            Task t = inv.getArgument(0);
            t.setId(200L);
            return t;
        });

        TaskResponse res = taskService.createTask(req, 1L);

        assertThat(res.id()).isEqualTo(200L);
        assertThat(res.assignedTo().id()).isEqualTo(2L);
    }

    @Test
    void deleteTask_notFound_throws() {
        when(taskRepository.existsById(5L)).thenReturn(false);
        assertThatThrownBy(() -> taskService.deleteTask(5L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteTask_softDeleteZero_throws() {
        when(taskRepository.existsById(5L)).thenReturn(true);
        when(taskRepository.softDeleteById(5L)).thenReturn(0);
        assertThatThrownBy(() -> taskService.deleteTask(5L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}

