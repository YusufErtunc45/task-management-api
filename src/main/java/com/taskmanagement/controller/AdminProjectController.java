package com.taskmanagement.controller;

import com.taskmanagement.dto.response.ApiResponse;
import com.taskmanagement.dto.response.ProjectResponse;
import com.taskmanagement.service.ProjectService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

/**
 * Admin maintenance for soft-deleted projects.
 */
@RestController
@RequestMapping("/api/admin/projects")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasRole('ADMIN')")
public class AdminProjectController {

    private final ProjectService projectService;

    @PostMapping("/{id}/restore")
    public ResponseEntity<ApiResponse<ProjectResponse>> restore(@PathVariable Long id) {
        log.info("Admin restore soft-deleted project id={}", id);
        ProjectResponse project = projectService.restoreSoftDeletedProject(id);
        return ResponseEntity.ok(ApiResponse.<ProjectResponse>builder()
                .success(true)
                .message("Project restored")
                .data(project)
                .timestamp(LocalDateTime.now())
                .build());
    }
}
