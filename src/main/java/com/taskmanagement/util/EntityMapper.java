package com.taskmanagement.util;

import com.taskmanagement.dto.response.CommentResponse;
import com.taskmanagement.dto.response.ProjectBriefResponse;
import com.taskmanagement.dto.response.ProjectResponse;
import com.taskmanagement.dto.response.TaskBriefResponse;
import com.taskmanagement.dto.response.TaskResponse;
import com.taskmanagement.dto.response.UserBriefResponse;
import com.taskmanagement.dto.response.UserResponse;
import com.taskmanagement.entity.Comment;
import com.taskmanagement.entity.Project;
import com.taskmanagement.entity.Task;
import com.taskmanagement.entity.User;

import java.util.HashSet;
import java.util.Set;

public final class EntityMapper {

    private EntityMapper() {
    }

    public static UserBriefResponse toUserBrief(User u) {
        if (u == null) {
            return null;
        }
        return new UserBriefResponse(
                u.getId(),
                u.getUsername(),
                u.getFirstName(),
                u.getLastName()
        );
    }

    public static ProjectBriefResponse toProjectBrief(Project p) {
        if (p == null) {
            return null;
        }
        return new ProjectBriefResponse(p.getId(), p.getName());
    }

    public static TaskBriefResponse toTaskBrief(Task t) {
        if (t == null) {
            return null;
        }
        return new TaskBriefResponse(t.getId(), t.getTitle());
    }

    public static UserResponse toUserResponse(User u) {
        if (u == null) {
            return null;
        }
        return new UserResponse(
                u.getId(),
                u.getUsername(),
                u.getEmail(),
                u.getFirstName(),
                u.getLastName(),
                u.getRole(),
                u.getIsActive(),
                u.getCreatedAt(),
                u.getUpdatedAt()
        );
    }

    public static ProjectResponse toProjectResponse(Project p, int membersCount, long tasksCount) {
        if (p == null) {
            return null;
        }
        return new ProjectResponse(
                p.getId(),
                p.getName(),
                p.getDescription(),
                toUserBrief(p.getOwner()),
                membersCount,
                (int) Math.min(tasksCount, Integer.MAX_VALUE),
                p.getIsActive(),
                p.getCreatedAt(),
                p.getUpdatedAt()
        );
    }

    public static TaskResponse toTaskResponse(Task t) {
        if (t == null) {
            return null;
        }
        Set<String> tags = t.getTags() == null ? Set.of() : new HashSet<>(t.getTags());
        int commentCount = t.getComments() == null ? 0 : t.getComments().size();
        return new TaskResponse(
                t.getId(),
                t.getTitle(),
                t.getDescription(),
                toProjectBrief(t.getProject()),
                toUserBrief(t.getAssignedTo()),
                toUserBrief(t.getCreator()),
                t.getPriority(),
                t.getStatus(),
                tags,
                t.getDueDate(),
                commentCount,
                t.getCreatedAt(),
                t.getUpdatedAt()
        );
    }

    public static CommentResponse toCommentResponse(Comment c) {
        if (c == null) {
            return null;
        }
        return new CommentResponse(
                c.getId(),
                c.getContent(),
                toUserBrief(c.getAuthor()),
                toTaskBrief(c.getTask()),
                c.getLikes(),
                c.getCreatedAt(),
                c.getUpdatedAt()
        );
    }
}
