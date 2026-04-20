package com.taskmanagement.service;

import com.taskmanagement.dto.request.CreateCommentRequest;
import com.taskmanagement.dto.request.UpdateCommentRequest;
import com.taskmanagement.dto.response.CommentResponse;
import com.taskmanagement.entity.Comment;
import com.taskmanagement.entity.Project;
import com.taskmanagement.entity.Task;
import com.taskmanagement.entity.User;
import com.taskmanagement.exception.BadRequestException;
import com.taskmanagement.exception.ResourceNotFoundException;
import com.taskmanagement.repository.CommentRepository;
import com.taskmanagement.repository.ProjectRepository;
import com.taskmanagement.repository.TaskRepository;
import com.taskmanagement.repository.UserRepository;
import com.taskmanagement.util.EntityMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * Task comments: CRUD, likes, and access aligned with task visibility rules.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(isolation = Isolation.READ_COMMITTED)
public class CommentService {

    private final CommentRepository commentRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;

    public CommentResponse addComment(CreateCommentRequest request, Long userId) {
        if (request == null) {
            throw new IllegalArgumentException("request must not be null");
        }
        requireId(request.getTaskId(), "taskId");
        requireId(userId, "author userId");
        if (!StringUtils.hasText(request.getContent())) {
            throw new BadRequestException("Comment content is required");
        }

        Task task = taskRepository.findById(request.getTaskId())
                .orElseThrow(() -> new ResourceNotFoundException("Task", "id", request.getTaskId()));
        User author = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        Comment c = new Comment();
        c.setContent(request.getContent().trim());
        c.setTask(task);
        c.setAuthor(author);
        c.setLikes(0);

        log.info("User {} added comment on task {}", userId, request.getTaskId());
        Comment saved = commentRepository.save(c);
        return EntityMapper.toCommentResponse(saved);
    }

    public CommentResponse addCommentForUser(
            CreateCommentRequest request, Long taskIdFromPath, Long userId, boolean isAdmin) {
        if (request == null) {
            throw new IllegalArgumentException("request must not be null");
        }
        if (request.getTaskId() != null && !request.getTaskId().equals(taskIdFromPath)) {
            throw new BadRequestException("taskId in body must match path or be omitted");
        }
        request.setTaskId(taskIdFromPath);
        Task task = taskRepository.findById(taskIdFromPath)
                .orElseThrow(() -> new ResourceNotFoundException("Task", "id", taskIdFromPath));
        assertCanViewTask(task, userId, isAdmin);
        return addComment(request, userId);
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> getCommentsByTask(Long taskId) {
        requireId(taskId, "taskId");
        if (!taskRepository.existsById(taskId)) {
            throw new ResourceNotFoundException("Task", "id", taskId);
        }
        log.debug("Listing comments for task {}", taskId);
        return commentRepository.findByTaskIdOrderByCreatedAtDesc(taskId).stream()
                .map(EntityMapper::toCommentResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> getCommentsByTaskForUser(Long taskId, Long userId, boolean isAdmin) {
        requireId(taskId, "taskId");
        Task task = taskRepository.findById(taskId)
                .orElseThrow(() -> new ResourceNotFoundException("Task", "id", taskId));
        assertCanViewTask(task, userId, isAdmin);
        return getCommentsByTask(taskId);
    }

    public CommentResponse updateComment(Long id, UpdateCommentRequest request) {
        requireId(id, "comment id");
        if (request == null || !StringUtils.hasText(request.getContent())) {
            throw new BadRequestException("Comment content is required");
        }
        Comment c = commentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Comment", "id", id));
        c.setContent(request.getContent().trim());
        log.info("Updated comment id={}", id);
        return EntityMapper.toCommentResponse(commentRepository.save(c));
    }

    public CommentResponse updateCommentForUser(
            Long id, UpdateCommentRequest request, Long userId, boolean isAdmin) {
        Comment c = commentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Comment", "id", id));
        assertCanViewTask(c.getTask(), userId, isAdmin);
        if (!isAdmin && (c.getAuthor() == null || !c.getAuthor().getId().equals(userId))) {
            throw new AccessDeniedException("Only the comment author or an admin may update this comment");
        }
        return updateComment(id, request);
    }

    public void deleteComment(Long id) {
        requireId(id, "comment id");
        if (!commentRepository.existsById(id)) {
            throw new ResourceNotFoundException("Comment", "id", id);
        }
        log.info("Deleting comment id={}", id);
        commentRepository.deleteById(id);
    }

    public void deleteCommentForUser(Long id, Long userId, boolean isAdmin) {
        requireId(id, "comment id");
        Comment c = commentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Comment", "id", id));
        assertCanViewTask(c.getTask(), userId, isAdmin);
        if (!isAdmin && (c.getAuthor() == null || !c.getAuthor().getId().equals(userId))) {
            throw new AccessDeniedException("Only the comment author or an admin may delete this comment");
        }
        deleteComment(id);
    }

    public CommentResponse likeComment(Long id) {
        requireId(id, "comment id");
        Comment c = commentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Comment", "id", id));
        int likes = c.getLikes() == null ? 0 : c.getLikes();
        c.setLikes(likes + 1);
        log.debug("Like on comment {}", id);
        return EntityMapper.toCommentResponse(commentRepository.save(c));
    }

    public CommentResponse likeCommentForUser(Long id, Long userId, boolean isAdmin) {
        Comment c = commentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Comment", "id", id));
        assertCanViewTask(c.getTask(), userId, isAdmin);
        return likeComment(id);
    }

    public CommentResponse unlikeComment(Long id) {
        requireId(id, "comment id");
        Comment c = commentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Comment", "id", id));
        int likes = c.getLikes() == null ? 0 : c.getLikes();
        c.setLikes(Math.max(0, likes - 1));
        log.debug("Unlike on comment {}", id);
        return EntityMapper.toCommentResponse(commentRepository.save(c));
    }

    public CommentResponse unlikeCommentForUser(Long id, Long userId, boolean isAdmin) {
        Comment c = commentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Comment", "id", id));
        assertCanViewTask(c.getTask(), userId, isAdmin);
        return unlikeComment(id);
    }

    private void assertProjectMember(Long projectId, Long userId) {
        Project p = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", projectId));
        if (p.getOwner() != null && p.getOwner().getId().equals(userId)) {
            return;
        }
        if (p.getMembers().stream().anyMatch(m -> m.getId().equals(userId))) {
            return;
        }
        throw new AccessDeniedException("You must be a member of this project");
    }

    private void assertCanViewTask(Task task, Long userId, boolean isAdmin) {
        if (isAdmin) {
            return;
        }
        if (task.getCreator() != null && task.getCreator().getId().equals(userId)) {
            return;
        }
        if (task.getAssignedTo() != null && task.getAssignedTo().getId().equals(userId)) {
            return;
        }
        assertProjectMember(task.getProject().getId(), userId);
    }

    private static void requireId(Long id, String label) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Invalid " + label);
        }
    }
}
