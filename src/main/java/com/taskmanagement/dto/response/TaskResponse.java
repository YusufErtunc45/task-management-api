package com.taskmanagement.dto.response;

import com.taskmanagement.entity.TaskPriority;
import com.taskmanagement.entity.TaskStatus;

import java.time.LocalDateTime;
import java.util.Set;

public record TaskResponse(
        Long id,
        String title,
        String description,
        ProjectBriefResponse project,
        UserBriefResponse assignedTo,
        UserBriefResponse createdBy,
        TaskPriority priority,
        TaskStatus status,
        Set<String> tags,
        LocalDateTime dueDate,
        int commentsCount,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
