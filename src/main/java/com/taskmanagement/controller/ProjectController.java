package com.taskmanagement.controller;

import com.taskmanagement.dto.request.CreateProjectRequest;
import com.taskmanagement.dto.request.UpdateProjectRequest;
import com.taskmanagement.dto.response.ApiResponse;
import com.taskmanagement.dto.response.PaginatedResponse;
import com.taskmanagement.dto.response.ProjectResponse;
import com.taskmanagement.dto.response.UserResponse;
import com.taskmanagement.security.UserPrincipal;
import com.taskmanagement.service.ExportService;
import com.taskmanagement.service.ProjectService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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

import java.time.LocalDateTime;

/**
 * Project REST API (Phase 6).
 */
@RestController
@RequestMapping("/api/projects")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("isAuthenticated()")
public class ProjectController {

    private final ProjectService projectService;
    private final ExportService exportService;

    @PostMapping
    public ResponseEntity<ApiResponse<ProjectResponse>> create(
            @Valid @RequestBody CreateProjectRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        log.info("Create project by user {}", principal.getUserId());
        ProjectResponse created = projectService.createProject(request, principal.getUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(wrap("Project created", created));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ProjectResponse>> getById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        ProjectResponse p = projectService.getProjectByIdForUser(id, principal.getUserId(), principal.isAdmin());
        return ResponseEntity.ok(wrap(p));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PaginatedResponse<ProjectResponse>>> listMine(
            @RequestParam(required = false) Boolean isActive,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false, defaultValue = "createdAt,desc") String sort,
            @AuthenticationPrincipal UserPrincipal principal) {
        PaginatedResponse<ProjectResponse> data = projectService.getProjectsForUserPage(
                principal.getUserId(), isActive, page, size, sort);
        return ResponseEntity.ok(wrap(data));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ProjectResponse>> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateProjectRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        ProjectResponse updated = projectService.updateProjectForUser(
                id, request, principal.getUserId(), principal.isAdmin());
        return ResponseEntity.ok(wrap("Project updated", updated));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        projectService.deleteProjectForUser(id, principal.getUserId(), principal.isAdmin());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/members/{userId}")
    public ResponseEntity<ApiResponse<Void>> addMember(
            @PathVariable Long id,
            @PathVariable Long userId,
            @AuthenticationPrincipal UserPrincipal principal) {
        projectService.addMemberToProjectForActor(id, userId, principal.getUserId(), principal.isAdmin());
        return ResponseEntity.ok(ApiResponse.<Void>builder()
                .success(true)
                .message("Member added")
                .data(null)
                .timestamp(LocalDateTime.now())
                .build());
    }

    @DeleteMapping("/{id}/members/{userId}")
    public ResponseEntity<Void> removeMember(
            @PathVariable Long id,
            @PathVariable Long userId,
            @AuthenticationPrincipal UserPrincipal principal) {
        projectService.removeMemberFromProjectForActor(id, userId, principal.getUserId(), principal.isAdmin());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/members")
    public ResponseEntity<ApiResponse<PaginatedResponse<UserResponse>>> members(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false, defaultValue = "username,asc") String sort,
            @AuthenticationPrincipal UserPrincipal principal) {
        PaginatedResponse<UserResponse> data = projectService.getProjectMembersForUser(
                id, principal.getUserId(), principal.isAdmin(), page, size, sort);
        return ResponseEntity.ok(wrap(data));
    }

    @GetMapping("/{id}/export")
    public ResponseEntity<byte[]> exportTasks(
            @PathVariable Long id,
            @RequestParam(defaultValue = "csv") String format,
            @AuthenticationPrincipal UserPrincipal principal) {
        projectService.getProjectByIdForUser(id, principal.getUserId(), principal.isAdmin());
        if (!"csv".equalsIgnoreCase(format)) {
            throw new com.taskmanagement.exception.BadRequestException("Only format=csv is supported");
        }
        byte[] body = exportService.exportProjectTasksToCsv(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=project-" + id + "-tasks.csv")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(body);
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
