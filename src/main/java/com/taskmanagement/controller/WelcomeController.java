package com.taskmanagement.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class WelcomeController {

    @GetMapping
    public ResponseEntity<Map<String, Object>> root() {
        return ResponseEntity.ok(Map.of(
                "name", "Task Management API",
                "version", "0.0.1-SNAPSHOT",
                "documentation", "/swagger-ui.html",
                "health", "/api/health"
        ));
    }

    @GetMapping("/info")
    public ResponseEntity<Map<String, Object>> info() {
        return ResponseEntity.ok(Map.of(
                "name", "Task Management API",
                "version", "0.0.1-SNAPSHOT",
                "description", "REST backend for tasks, projects, and team collaboration.",
                "features", List.of(
                        "JWT authentication (Phase 5)",
                        "CRUD for users, projects, tasks, comments",
                        "OpenAPI 3 documentation",
                        "Pagination, search, and extras (later phases)"
                )
        ));
    }
}
