package com.taskmanagement.controller;

import com.taskmanagement.dto.request.CreateCommentRequest;
import com.taskmanagement.dto.request.UpdateCommentRequest;
import com.taskmanagement.dto.response.ApiResponse;
import com.taskmanagement.dto.response.CommentResponse;
import com.taskmanagement.security.UserPrincipal;
import com.taskmanagement.service.CommentService;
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
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;

/**
 * REST API for task comments (CRUD and likes).
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("isAuthenticated()")
public class CommentController {

    private final CommentService commentService;

    @PostMapping("/tasks/{taskId}/comments")
    public ResponseEntity<ApiResponse<CommentResponse>> createComment(
            @PathVariable Long taskId,
            @Valid @RequestBody CreateCommentRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        log.info("Create comment on task {} by user {}", taskId, principal.getUserId());
        CommentResponse created = commentService.addCommentForUser(
                request, taskId, principal.getUserId(), principal.isAdmin());
        return ResponseEntity.status(HttpStatus.CREATED).body(wrap("Comment created", created));
    }

    @GetMapping("/tasks/{taskId}/comments")
    public ResponseEntity<ApiResponse<List<CommentResponse>>> listComments(
            @PathVariable Long taskId,
            @AuthenticationPrincipal UserPrincipal principal) {
        List<CommentResponse> list = commentService.getCommentsByTaskForUser(
                taskId, principal.getUserId(), principal.isAdmin());
        return ResponseEntity.ok(wrap(list));
    }

    @PutMapping("/comments/{id}")
    public ResponseEntity<ApiResponse<CommentResponse>> updateComment(
            @PathVariable Long id,
            @Valid @RequestBody UpdateCommentRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        CommentResponse updated = commentService.updateCommentForUser(
                id, request, principal.getUserId(), principal.isAdmin());
        return ResponseEntity.ok(wrap("Comment updated", updated));
    }

    @DeleteMapping("/comments/{id}")
    public ResponseEntity<Void> deleteComment(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        commentService.deleteCommentForUser(id, principal.getUserId(), principal.isAdmin());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/comments/{id}/like")
    public ResponseEntity<ApiResponse<CommentResponse>> like(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        CommentResponse updated = commentService.likeCommentForUser(
                id, principal.getUserId(), principal.isAdmin());
        return ResponseEntity.ok(wrap("Like recorded", updated));
    }

    @PostMapping("/comments/{id}/unlike")
    public ResponseEntity<ApiResponse<CommentResponse>> unlike(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        CommentResponse updated = commentService.unlikeCommentForUser(
                id, principal.getUserId(), principal.isAdmin());
        return ResponseEntity.ok(wrap("Like removed", updated));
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
