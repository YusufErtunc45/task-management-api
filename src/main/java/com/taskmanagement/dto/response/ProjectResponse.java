package com.taskmanagement.dto.response;

import java.time.LocalDateTime;

public record ProjectResponse(
        Long id,
        String name,
        String description,
        UserBriefResponse owner,
        Integer membersCount,
        Integer tasksCount,
        Boolean isActive,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
