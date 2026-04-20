package com.taskmanagement.dto.response;

import java.time.LocalDateTime;

public record CommentResponse(
        Long id,
        String content,
        UserBriefResponse author,
        TaskBriefResponse task,
        Integer likes,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
