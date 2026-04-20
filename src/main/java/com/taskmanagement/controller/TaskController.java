package com.taskmanagement.controller;

import com.taskmanagement.dto.request.AssignTaskRequest;
import com.taskmanagement.dto.request.CreateTaskRequest;
import com.taskmanagement.dto.request.UpdateTaskPriorityRequest;
import com.taskmanagement.dto.request.UpdateTaskRequest;
import com.taskmanagement.dto.request.UpdateTaskStatusRequest;
import com.taskmanagement.dto.response.ApiResponse;
import com.taskmanagement.dto.response.PaginatedResponse;
import com.taskmanagement.dto.response.TaskResponse;
import com.taskmanagement.entity.TaskPriority;
import com.taskmanagement.entity.TaskStatus;
import com.taskmanagement.security.UserPrincipal;
import com.taskmanagement.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/**
 * Task REST API (Phase 6).
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("isAuthenticated()")
public class TaskController {

    private final TaskService taskService;

    @PostMapping("/projects/{projectId}/tasks")
    public ResponseEntity<ApiResponse<TaskResponse>> createTask(
            @PathVariable Long projectId,
            @Valid @RequestBody CreateTaskRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        log.info("Create task in project {} by user {}", projectId, principal.getUserId());
        TaskResponse created = taskService.createTaskInProject(projectId, request, principal.getUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(wrap("Task created", created));
    }

    /**
     * Paginated task list (same filters as {@code /tasks/search}; supports {@code GET /api/tasks?page=&size=&sort=}).
     */
    @GetMapping("/tasks")
    public ResponseEntity<ApiResponse<PaginatedResponse<TaskResponse>>> listTasksPaged(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) TaskPriority priority,
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dueDateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dueDateTo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false, defaultValue = "createdAt,desc") String sort,
            @AuthenticationPrincipal UserPrincipal principal) {
        PaginatedResponse<TaskResponse> data = taskService.searchTasksForUser(
                q, status, priority, projectId, dueDateFrom, dueDateTo,
                principal.getUserId(), principal.isAdmin(), page, size, sort);
        return ResponseEntity.ok(wrap("Tasks", data));
    }

    @GetMapping("/tasks/search")
    public ResponseEntity<ApiResponse<PaginatedResponse<TaskResponse>>> searchTasks(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) TaskPriority priority,
            @RequestParam(required = false) Long projectId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dueDateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dueDateTo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false, defaultValue = "createdAt,desc") String sort,
            @AuthenticationPrincipal UserPrincipal principal) {
        PaginatedResponse<TaskResponse> data = taskService.searchTasksForUser(
                q, status, priority, projectId, dueDateFrom, dueDateTo,
                principal.getUserId(), principal.isAdmin(), page, size, sort);
        return ResponseEntity.ok(wrap("Search results", data));
    }

    @GetMapping("/tasks/{id}")
    public ResponseEntity<ApiResponse<TaskResponse>> getTask(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        TaskResponse task = taskService.getTaskByIdForUser(id, principal.getUserId(), principal.isAdmin());
        return ResponseEntity.ok(wrap(task));
    }

    @GetMapping("/projects/{projectId}/tasks")
    public ResponseEntity<ApiResponse<PaginatedResponse<TaskResponse>>> listProjectTasks(
            @PathVariable Long projectId,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) TaskPriority priority,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dueDateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dueDateTo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false, defaultValue = "createdAt,desc") String sort,
            @AuthenticationPrincipal UserPrincipal principal) {
        PaginatedResponse<TaskResponse> data = taskService.getTasksByProjectForUser(
                projectId, principal.getUserId(), principal.isAdmin(), status, priority,
                dueDateFrom, dueDateTo, page, size, sort);
        return ResponseEntity.ok(wrap(data));
    }

    @PutMapping("/tasks/{id}")
    public ResponseEntity<ApiResponse<TaskResponse>> updateTask(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTaskRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        TaskResponse updated = taskService.updateTaskForUser(id, request, principal.getUserId(), principal.isAdmin());
        return ResponseEntity.ok(wrap("Task updated", updated));
    }

    @DeleteMapping("/tasks/{id}")
    public ResponseEntity<Void> deleteTask(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        taskService.deleteTaskForUser(id, principal.getUserId(), principal.isAdmin());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/tasks/{id}/status")
    public ResponseEntity<ApiResponse<TaskResponse>> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTaskStatusRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        TaskResponse updated = taskService.updateTaskStatusForUser(id, request, principal.getUserId(), principal.isAdmin());
        return ResponseEntity.ok(wrap("Status updated", updated));
    }

    @PutMapping("/tasks/{id}/priority")
    public ResponseEntity<ApiResponse<TaskResponse>> updatePriority(
            @PathVariable Long id,
            @Valid @RequestBody UpdateTaskPriorityRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        TaskResponse updated = taskService.updateTaskPriorityForUser(id, request, principal.getUserId(), principal.isAdmin());
        return ResponseEntity.ok(wrap("Priority updated", updated));
    }

    @PutMapping("/tasks/{id}/assign")
    public ResponseEntity<ApiResponse<TaskResponse>> assign(
            @PathVariable Long id,
            @Valid @RequestBody AssignTaskRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        TaskResponse updated = taskService.assignTaskForUser(
                id, request.getUserId(), principal.getUserId(), principal.isAdmin());
        return ResponseEntity.ok(wrap("Task assigned", updated));
    }

    @GetMapping("/users/{userId}/tasks")
    public ResponseEntity<ApiResponse<PaginatedResponse<TaskResponse>>> tasksForUser(
            @PathVariable Long userId,
            @RequestParam(required = false) TaskStatus status,
            @RequestParam(required = false) TaskPriority priority,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dueDateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dueDateTo,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false, defaultValue = "createdAt,desc") String sort,
            @AuthenticationPrincipal UserPrincipal principal) {
        PaginatedResponse<TaskResponse> data = taskService.getTasksAssignedToUserForViewer(
                userId, principal.getUserId(), principal.isAdmin(), status, priority,
                dueDateFrom, dueDateTo, page, size, sort);
        return ResponseEntity.ok(wrap(data));
    }

    private static <T> ApiResponse<T> wrap(T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .data(data)
                .timestamp(LocalDateTime.now())
                .build();
    }

    private static <T> ApiResponse<T> wrap(String message, T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .message(message)
                .data(data)
                .timestamp(LocalDateTime.now())
                .build();
    }
}
