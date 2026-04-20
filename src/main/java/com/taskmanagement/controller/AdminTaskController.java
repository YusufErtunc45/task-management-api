package com.taskmanagement.controller;

import com.taskmanagement.dto.response.ApiResponse;
import com.taskmanagement.dto.response.TaskResponse;
import com.taskmanagement.service.TaskService;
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
 * Admin maintenance for soft-deleted tasks (Phase 6.3).
 */
@RestController
@RequestMapping("/api/admin/tasks")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasRole('ADMIN')")
public class AdminTaskController {

    private final TaskService taskService;

    @PostMapping("/{id}/restore")
    public ResponseEntity<ApiResponse<TaskResponse>> restore(@PathVariable Long id) {
        log.info("Admin restore soft-deleted task id={}", id);
        TaskResponse task = taskService.restoreSoftDeletedTask(id);
        return ResponseEntity.ok(ApiResponse.<TaskResponse>builder()
                .success(true)
                .message("Task restored")
                .data(task)
                .timestamp(LocalDateTime.now())
                .build());
    }
}
