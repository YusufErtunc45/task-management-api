package com.taskmanagement.dto.request;

import com.taskmanagement.entity.TaskPriority;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateTaskPriorityRequest {

    @NotNull(message = "priority is required")
    private TaskPriority priority;
}
