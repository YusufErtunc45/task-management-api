package com.taskmanagement.dto.request;

import com.taskmanagement.entity.TaskPriority;
import com.taskmanagement.entity.TaskStatus;
import com.taskmanagement.validation.FutureDateIfPresent;
import com.taskmanagement.validation.ValidTaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateTaskRequest {

    /** Set from URL when using POST /api/projects/{projectId}/tasks; may be omitted in body. */
    private Long projectId;

    @NotBlank(message = "Title is required")
    @Size(min = 3, max = 200, message = "Title must be 3-200 characters")
    private String title;

    @Size(max = 2000)
    private String description;

    @NotNull(message = "priority is required")
    private TaskPriority priority;

    @ValidTaskStatus
    private TaskStatus status;

    private Long assignedToId;

    @FutureDateIfPresent
    private LocalDateTime dueDate;

    @Size(max = 5, message = "At most 5 tags")
    private Set<@Size(min = 1, max = 50) String> tags = new HashSet<>();
}
