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
import com.taskmanagement.util.EntityMapper;
import com.taskmanagement.util.PaginationUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Task lifecycle, assignment, and queries.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(isolation = Isolation.READ_COMMITTED)
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    public TaskResponse createTaskInProject(Long projectId, CreateTaskRequest request, Long creatorId) {
        if (request.getProjectId() != null && !request.getProjectId().equals(projectId)) {
            throw new BadRequestException("projectId in body must match path or be omitted");
        }
        request.setProjectId(projectId);
        assertProjectMember(projectId, creatorId);
        return createTask(request, creatorId);
    }

    public TaskResponse createTask(CreateTaskRequest request, Long userId) {
        if (request == null) {
            throw new IllegalArgumentException("request must not be null");
        }
        requireId(request.getProjectId(), "projectId");
        requireId(userId, "creator userId");

        Long projectId = request.getProjectId();
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", projectId));
        User creator = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        LocalDateTime due = request.getDueDate();
        assertDueDateInFuture(due);

        User assignee = null;
        if (request.getAssignedToId() != null) {
            requireId(request.getAssignedToId(), "assignedToId");
            assignee = userRepository.findById(request.getAssignedToId())
                    .orElseThrow(() -> new ResourceNotFoundException("User", "id", request.getAssignedToId()));
        }

        Task task = new Task();
        task.setTitle(request.getTitle().trim());
        task.setDescription(request.getDescription());
        task.setStatus(request.getStatus() != null ? request.getStatus() : TaskStatus.TODO);
        task.setPriority(request.getPriority());
        task.setProject(project);
        task.setCreator(creator);
        task.setAssignedTo(assignee);
        task.setDueDate(due);
        if (request.getTags() != null && !request.getTags().isEmpty()) {
            task.setTags(normalizeTags(request.getTags()));
        }

        log.info("Creating task '{}' in project {}", task.getTitle(), projectId);
        Task saved = taskRepository.save(task);
        return EntityMapper.toTaskResponse(saved);
    }

    @Transactional(readOnly = true)
    public TaskResponse getTaskById(Long id) {
        requireId(id, "task id");
        log.debug("Fetching task id={}", id);
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task", "id", id));
        return EntityMapper.toTaskResponse(task);
    }

    @Transactional(readOnly = true)
    public TaskResponse getTaskByIdForUser(Long id, Long userId, boolean isAdmin) {
        requireId(id, "task id");
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task", "id", id));
        assertCanViewTask(task, userId, isAdmin);
        return EntityMapper.toTaskResponse(task);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getTasksByProjectId(Long projectId) {
        requireId(projectId, "projectId");
        if (!projectRepository.existsById(projectId)) {
            throw new ResourceNotFoundException("Project", "id", projectId);
        }
        log.debug("Listing tasks for project {}", projectId);
        return taskRepository.findByProjectIdOrderByPriorityDescDueDateAsc(projectId).stream()
                .map(EntityMapper::toTaskResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public PaginatedResponse<TaskResponse> getTasksByProjectForUser(
            Long projectId,
            Long userId,
            boolean isAdmin,
            TaskStatus status,
            TaskPriority priority,
            LocalDateTime dueDateFrom,
            LocalDateTime dueDateTo,
            int page,
            int size,
            String sort) {
        requireId(projectId, "projectId");
        if (!projectRepository.existsById(projectId)) {
            throw new ResourceNotFoundException("Project", "id", projectId);
        }
        if (!isAdmin) {
            assertProjectMember(projectId, userId);
        }
        Pageable pageable = PaginationUtil.createPageable(page, size, sort);
        Page<Task> result = taskRepository.findByProjectWithFilters(
                projectId, status, priority, dueDateFrom, dueDateTo, pageable);
        return PaginatedResponse.fromPage(result.map(EntityMapper::toTaskResponse));
    }

    @Transactional(readOnly = true)
    public PaginatedResponse<TaskResponse> searchTasksForUser(
            String q,
            TaskStatus status,
            TaskPriority priority,
            Long projectId,
            LocalDateTime dueDateFrom,
            LocalDateTime dueDateTo,
            Long userId,
            boolean isAdmin,
            int page,
            int size,
            String sort) {
        Pageable pageable = PaginationUtil.createPageable(page, size, sort);
        String keyword = StringUtils.hasText(q) ? q.trim() : null;
        Page<Task> result = isAdmin
                ? taskRepository.searchAll(keyword, status, priority, projectId, dueDateFrom, dueDateTo, pageable)
                : taskRepository.searchVisibleToUser(
                        userId, keyword, status, priority, projectId, dueDateFrom, dueDateTo, pageable);
        return PaginatedResponse.fromPage(result.map(EntityMapper::toTaskResponse));
    }

    @Transactional(readOnly = true)
    public PaginatedResponse<TaskResponse> getTasksAssignedToUserForViewer(
            Long targetUserId,
            Long currentUserId,
            boolean isAdmin,
            TaskStatus status,
            TaskPriority priority,
            LocalDateTime dueDateFrom,
            LocalDateTime dueDateTo,
            int page,
            int size,
            String sort) {
        requireId(targetUserId, "userId");
        if (!userRepository.existsById(targetUserId)) {
            throw new ResourceNotFoundException("User", "id", targetUserId);
        }
        if (!isAdmin && !targetUserId.equals(currentUserId)) {
            throw new AccessDeniedException("You can only list tasks assigned to yourself");
        }
        Pageable pageable = PaginationUtil.createPageable(page, size, sort);
        Page<Task> result = taskRepository.findAssignedToUserFiltered(
                targetUserId, status, priority, dueDateFrom, dueDateTo, pageable);
        return PaginatedResponse.fromPage(result.map(EntityMapper::toTaskResponse));
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getTasksByAssignedUser(Long userId) {
        requireId(userId, "userId");
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User", "id", userId);
        }
        return taskRepository.findByAssignedToId(userId).stream()
                .map(EntityMapper::toTaskResponse)
                .toList();
    }

    public TaskResponse updateTaskForUser(Long id, UpdateTaskRequest request, Long userId, boolean isAdmin) {
        requireId(id, "task id");
        if (request == null) {
            throw new IllegalArgumentException("request must not be null");
        }
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task", "id", id));
        assertCanModifyTask(task, userId, isAdmin);
        return applyUpdateTask(task, request);
    }

    public TaskResponse updateTask(Long id, UpdateTaskRequest request) {
        requireId(id, "task id");
        if (request == null) {
            throw new IllegalArgumentException("request must not be null");
        }
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task", "id", id));
        return applyUpdateTask(task, request);
    }

    private TaskResponse applyUpdateTask(Task task, UpdateTaskRequest request) {
        Long id = task.getId();

        if (request.getStatus() != null && request.getStatus() != task.getStatus()) {
            validateStatusTransition(task.getStatus(), request.getStatus());
            log.info("Task {} status {} -> {}", id, task.getStatus(), request.getStatus());
            task.setStatus(request.getStatus());
        }
        if (StringUtils.hasText(request.getTitle())) {
            task.setTitle(request.getTitle().trim());
        }
        if (request.getDescription() != null) {
            task.setDescription(request.getDescription());
        }
        if (request.getPriority() != null) {
            task.setPriority(request.getPriority());
        }
        if (request.getAssignedToId() != null) {
            requireId(request.getAssignedToId(), "assignedToId");
            User assignee = userRepository.findById(request.getAssignedToId())
                    .orElseThrow(() -> new ResourceNotFoundException("User", "id", request.getAssignedToId()));
            task.setAssignedTo(assignee);
        }
        if (request.getDueDate() != null) {
            assertDueDateInFuture(request.getDueDate());
            task.setDueDate(request.getDueDate());
        }

        log.debug("Persisting task id={}", id);
        return EntityMapper.toTaskResponse(taskRepository.save(task));
    }

    public TaskResponse updateTaskStatusForUser(Long id, UpdateTaskStatusRequest request, Long userId, boolean isAdmin) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task", "id", id));
        assertCanModifyTask(task, userId, isAdmin);
        return updateTaskStatus(id, request);
    }

    public TaskResponse updateTaskPriorityForUser(Long id, UpdateTaskPriorityRequest request, Long userId, boolean isAdmin) {
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task", "id", id));
        assertCanModifyTask(task, userId, isAdmin);
        return updateTaskPriority(id, request);
    }

    public TaskResponse updateTaskStatus(Long id, TaskStatus newStatus) {
        requireId(id, "task id");
        if (newStatus == null) {
            throw new IllegalArgumentException("status required");
        }
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task", "id", id));
        TaskStatus old = task.getStatus();
        validateStatusTransition(old, newStatus);
        task.setStatus(newStatus);
        log.info("Task {} status {} -> {}", id, old, newStatus);
        return EntityMapper.toTaskResponse(taskRepository.save(task));
    }

    public TaskResponse updateTaskPriority(Long id, TaskPriority newPriority) {
        requireId(id, "task id");
        if (newPriority == null) {
            throw new IllegalArgumentException("priority required");
        }
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task", "id", id));
        log.info("Task {} priority {} -> {}", id, task.getPriority(), newPriority);
        task.setPriority(newPriority);
        return EntityMapper.toTaskResponse(taskRepository.save(task));
    }

    public TaskResponse updateTaskStatus(Long id, UpdateTaskStatusRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("request must not be null");
        }
        return updateTaskStatus(id, request.getStatus());
    }

    public TaskResponse updateTaskPriority(Long id, UpdateTaskPriorityRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("request must not be null");
        }
        return updateTaskPriority(id, request.getPriority());
    }

    public void deleteTask(Long id) {
        requireId(id, "task id");
        log.info("Soft-deleting task id={}", id);
        if (!taskRepository.existsById(id)) {
            throw new ResourceNotFoundException("Task", "id", id);
        }
        int n = taskRepository.softDeleteById(id);
        if (n == 0) {
            throw new ResourceNotFoundException("Task", "id", id);
        }
    }

    public void deleteTaskForUser(Long id, Long currentUserId, boolean isAdmin) {
        requireId(id, "task id");
        Task task = taskRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Task", "id", id));
        if (!isAdmin && (task.getCreator() == null || !task.getCreator().getId().equals(currentUserId))) {
            throw new AccessDeniedException("Only the task creator or an admin may delete this task");
        }
        log.info("Soft-deleting task id={}", id);
        int n = taskRepository.softDeleteById(id);
        if (n == 0) {
            throw new ResourceNotFoundException("Task", "id", id);
        }
    }

    /**
     * Restores a soft-deleted row (native update); only for admin API.
     */
    @Transactional
    public TaskResponse restoreSoftDeletedTask(Long id) {
        requireId(id, "task id");
        int n = taskRepository.restoreSoftDeletedById(id);
        if (n == 0) {
            throw new ResourceNotFoundException("Task", "id", id);
        }
        return getTaskById(id);
    }

    public TaskResponse assignTaskToUser(Long taskId, Long userId) {
        requireId(taskId, "taskId");
        requireId(userId, "userId");
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task", "id", taskId));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        log.info("Assigning task {} to user {}", taskId, userId);
        task.setAssignedTo(user);
        Task saved = taskRepository.save(task);
        emailService.sendTaskAssignmentEmail(saved, user);
        return EntityMapper.toTaskResponse(saved);
    }

    public TaskResponse assignTaskForUser(Long taskId, Long assigneeId, Long actorId, boolean isAdmin) {
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task", "id", taskId));
        Long projectId = task.getProject().getId();
        if (!isAdmin) {
            assertProjectMember(projectId, actorId);
        }
        return assignTaskToUser(taskId, assigneeId);
    }

    public TaskResponse unassignTask(Long taskId) {
        requireId(taskId, "taskId");
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task", "id", taskId));
        log.info("Unassigning task {}", taskId);
        task.setAssignedTo(null);
        return EntityMapper.toTaskResponse(taskRepository.save(task));
    }

    public TaskResponse addTagToTask(Long taskId, String tag) {
        requireId(taskId, "taskId");
        if (!StringUtils.hasText(tag)) {
            throw new BadRequestException("Tag must not be blank");
        }
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task", "id", taskId));
        String t = tag.trim();
        if (task.getTags().size() >= 5 && !task.getTags().contains(t)) {
            throw new BadRequestException("At most 5 tags allowed per task");
        }
        task.getTags().add(t);
        log.debug("Added tag '{}' to task {}", t, taskId);
        return EntityMapper.toTaskResponse(taskRepository.save(task));
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getTasksByStatus(TaskStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("status required");
        }
        return taskRepository.findByStatus(status).stream().map(EntityMapper::toTaskResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getTasksByDueDate(LocalDateTime startDate, LocalDateTime endDate) {
        if (startDate == null || endDate == null) {
            throw new IllegalArgumentException("startDate and endDate are required");
        }
        if (endDate.isBefore(startDate)) {
            throw new BadRequestException("endDate must be on or after startDate");
        }
        return taskRepository.findByDueDateBetween(startDate, endDate).stream()
                .map(EntityMapper::toTaskResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> searchTasks(String keyword) {
        if (!StringUtils.hasText(keyword)) {
            log.debug("Empty search keyword; returning empty list");
            return List.of();
        }
        String q = keyword.trim();
        return taskRepository.searchByKeyword(q).stream().map(EntityMapper::toTaskResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getTasksByPriority(TaskPriority priority) {
        if (priority == null) {
            throw new IllegalArgumentException("priority required");
        }
        return taskRepository.findByPriority(priority).stream().map(EntityMapper::toTaskResponse).toList();
    }

    private static void assertDueDateInFuture(LocalDateTime due) {
        if (due != null && !due.isAfter(LocalDateTime.now())) {
            throw new BadRequestException("Due date must be in the future");
        }
    }

    private static void validateStatusTransition(TaskStatus from, TaskStatus to) {
        if (from == TaskStatus.DONE && to != TaskStatus.DONE) {
            throw new OperationNotAllowedException("Cannot reopen a DONE task (requested: " + to + ")");
        }
    }

    private static Set<String> normalizeTags(Set<String> raw) {
        Set<String> out = new HashSet<>();
        for (String s : raw) {
            if (StringUtils.hasText(s)) {
                out.add(s.trim());
            }
        }
        return out;
    }

    private void assertProjectMember(Long projectId, Long userId) {
        Project p = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", projectId));
        if (p.getOwner() != null && p.getOwner().getId().equals(userId)) {
            return;
        }
        if (p.getMembers().stream().anyMatch(m -> m.getId().equals(userId))) {
            return;
        }
        throw new AccessDeniedException("You must be a member of this project");
    }

    private void assertCanViewTask(Task task, Long userId, boolean isAdmin) {
        if (isAdmin) {
            return;
        }
        if (task.getCreator() != null && task.getCreator().getId().equals(userId)) {
            return;
        }
        if (task.getAssignedTo() != null && task.getAssignedTo().getId().equals(userId)) {
            return;
        }
        assertProjectMember(task.getProject().getId(), userId);
    }

    private void assertCanModifyTask(Task task, Long userId, boolean isAdmin) {
        if (isAdmin) {
            return;
        }
        if (task.getCreator() != null && task.getCreator().getId().equals(userId)) {
            return;
        }
        if (task.getAssignedTo() != null && task.getAssignedTo().getId().equals(userId)) {
            return;
        }
        throw new AccessDeniedException("Only creator, assignee, or admin may modify this task");
    }

    private static void requireId(Long id, String label) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Invalid " + label);
        }
    }
}
