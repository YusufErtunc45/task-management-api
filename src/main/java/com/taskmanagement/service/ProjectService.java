package com.taskmanagement.service;

import com.taskmanagement.dto.request.CreateProjectRequest;
import com.taskmanagement.dto.request.UpdateProjectRequest;
import com.taskmanagement.dto.response.PaginatedResponse;
import com.taskmanagement.dto.response.ProjectResponse;
import com.taskmanagement.dto.response.TaskResponse;
import com.taskmanagement.dto.response.UserResponse;
import com.taskmanagement.entity.Project;
import com.taskmanagement.entity.User;
import com.taskmanagement.exception.DuplicateResourceException;
import com.taskmanagement.exception.OperationNotAllowedException;
import com.taskmanagement.exception.ResourceNotFoundException;
import com.taskmanagement.repository.ProjectRepository;
import com.taskmanagement.repository.TaskRepository;
import com.taskmanagement.repository.UserRepository;
import com.taskmanagement.util.EntityMapper;
import com.taskmanagement.util.PaginationUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Project CRUD, membership, and task listing.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(isolation = Isolation.READ_COMMITTED)
public class ProjectService {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final TaskRepository taskRepository;

    public ProjectResponse createProject(CreateProjectRequest request, Long userId) {
        if (request == null || !StringUtils.hasText(request.getName())) {
            throw new IllegalArgumentException("Project name is required");
        }
        requireId(userId, "owner userId");
        log.info("Creating project '{}' for owner {}", request.getName(), userId);
        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        Project p = new Project();
        p.setName(request.getName().trim());
        p.setDescription(request.getDescription());
        p.setOwner(owner);
        p.setIsActive(true);
        Project saved = projectRepository.save(p);
        return mapProject(saved);
    }

    @Transactional(readOnly = true)
    public ProjectResponse getProjectById(Long id) {
        requireId(id, "project id");
        log.debug("Fetching project id={}", id);
        Project p = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", id));
        return mapProject(p);
    }

    @Transactional(readOnly = true)
    public ProjectResponse getProjectByIdForUser(Long id, Long userId, boolean isAdmin) {
        requireId(id, "project id");
        Project p = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", id));
        if (!isAdmin) {
            assertProjectMember(p, userId);
        }
        return mapProject(p);
    }

    @Transactional(readOnly = true)
    public PaginatedResponse<ProjectResponse> getProjectsForUserPage(
            Long userId,
            Boolean isActive,
            int page,
            int size,
            String sort) {
        requireId(userId, "userId");
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User", "id", userId);
        }
        Pageable pageable = PaginationUtil.createPageable(page, size, sort);
        Page<Project> result = projectRepository.findAccessibleForUser(userId, isActive, pageable);
        return PaginatedResponse.fromPage(result.map(this::mapProject));
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> getProjectsByUserId(Long userId) {
        requireId(userId, "userId");
        log.debug("Listing projects for user {}", userId);
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User", "id", userId);
        }
        User u = userRepository.getReferenceById(userId);
        Map<Long, Project> byId = new LinkedHashMap<>();
        projectRepository.findByOwnerId(userId).forEach(p -> byId.put(p.getId(), p));
        projectRepository.findByMembersContains(u).forEach(p -> byId.putIfAbsent(p.getId(), p));
        return new ArrayList<>(byId.values()).stream().map(this::mapProject).toList();
    }

    public ProjectResponse updateProjectForUser(Long id, UpdateProjectRequest request, Long userId, boolean isAdmin) {
        requireId(id, "project id");
        if (request == null) {
            throw new IllegalArgumentException("request must not be null");
        }
        Project p = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", id));
        assertOwnerOrAdmin(p, userId, isAdmin);
        return applyUpdateProject(p, request, id);
    }

    public ProjectResponse updateProject(Long id, UpdateProjectRequest request) {
        requireId(id, "project id");
        if (request == null) {
            throw new IllegalArgumentException("request must not be null");
        }
        log.info("Updating project id={}", id);
        Project p = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", id));
        return applyUpdateProject(p, request, id);
    }

    private ProjectResponse applyUpdateProject(Project p, UpdateProjectRequest request, Long id) {
        log.info("Updating project id={}", id);
        if (StringUtils.hasText(request.getName())) {
            p.setName(request.getName().trim());
        }
        if (request.getDescription() != null) {
            p.setDescription(request.getDescription());
        }
        if (request.getIsActive() != null) {
            p.setIsActive(request.getIsActive());
        }
        return mapProject(projectRepository.save(p));
    }

    public void deleteProject(Long id) {
        requireId(id, "project id");
        log.info("Soft-deleting project id={}", id);
        if (!projectRepository.existsById(id)) {
            throw new ResourceNotFoundException("Project", "id", id);
        }
        int n = projectRepository.softDeleteById(id);
        if (n == 0) {
            throw new ResourceNotFoundException("Project", "id", id);
        }
    }

    public void deleteProjectForUser(Long id, Long userId, boolean isAdmin) {
        requireId(id, "project id");
        Project p = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", id));
        assertOwnerOrAdmin(p, userId, isAdmin);
        log.info("Soft-deleting project id={}", id);
        int n = projectRepository.softDeleteById(id);
        if (n == 0) {
            throw new ResourceNotFoundException("Project", "id", id);
        }
    }

    /**
     * Restores a soft-deleted project row (native update); intended for admin API only.
     */
    public ProjectResponse restoreSoftDeletedProject(Long id) {
        requireId(id, "project id");
        int n = projectRepository.restoreSoftDeletedById(id);
        if (n == 0) {
            throw new ResourceNotFoundException("Project", "id", id);
        }
        return getProjectById(id);
    }

    @Transactional(readOnly = true)
    public List<ProjectResponse> getAllProjects() {
        log.debug("Listing all projects");
        return projectRepository.findAll().stream().map(this::mapProject).toList();
    }

    public void addMemberToProjectForActor(Long projectId, Long newMemberId, Long actorId, boolean isAdmin) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", projectId));
        assertOwnerOrAdmin(project, actorId, isAdmin);
        addMemberToProject(projectId, newMemberId);
    }

    public void removeMemberFromProjectForActor(Long projectId, Long memberId, Long actorId, boolean isAdmin) {
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", projectId));
        assertOwnerOrAdmin(project, actorId, isAdmin);
        removeMemberFromProject(projectId, memberId);
    }

    public void addMemberToProject(Long projectId, Long userId) {
        requireId(projectId, "projectId");
        requireId(userId, "userId");
        log.info("Adding member {} to project {}", userId, projectId);
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", projectId));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        if (project.getOwner() != null && project.getOwner().getId().equals(userId)) {
            throw new DuplicateResourceException("Owner is already part of the project team");
        }
        if (project.getMembers().stream().anyMatch(m -> m.getId().equals(userId))) {
            throw new DuplicateResourceException("User is already a member");
        }
        project.getMembers().add(user);
        projectRepository.save(project);
    }

    public void removeMemberFromProject(Long projectId, Long userId) {
        requireId(projectId, "projectId");
        requireId(userId, "userId");
        log.info("Removing member {} from project {}", userId, projectId);
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", projectId));
        if (project.getOwner() != null && project.getOwner().getId().equals(userId)) {
            throw new OperationNotAllowedException("Cannot remove project owner");
        }
        boolean removed = project.getMembers().removeIf(m -> m.getId().equals(userId));
        if (!removed) {
            throw new ResourceNotFoundException("User is not a member of this project");
        }
        projectRepository.save(project);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getProjectMembers(Long projectId) {
        requireId(projectId, "projectId");
        log.debug("Listing members for project {}", projectId);
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", projectId));
        List<UserResponse> list = new ArrayList<>();
        if (project.getOwner() != null) {
            list.add(EntityMapper.toUserResponse(project.getOwner()));
        }
        project.getMembers().stream()
                .filter(m -> project.getOwner() == null || !m.getId().equals(project.getOwner().getId()))
                .map(EntityMapper::toUserResponse)
                .forEach(list::add);
        return list;
    }

    @Transactional(readOnly = true)
    public PaginatedResponse<UserResponse> getProjectMembersForUser(
            Long projectId,
            Long userId,
            boolean isAdmin,
            int page,
            int size,
            String sort) {
        requireId(projectId, "projectId");
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", projectId));
        if (!isAdmin) {
            assertProjectMember(project, userId);
        }
        List<UserResponse> all = getProjectMembers(projectId);
        Pageable pageable = PaginationUtil.createPageable(page, size, sort);
        int start = (int) pageable.getOffset();
        int end = Math.min(start + pageable.getPageSize(), all.size());
        List<UserResponse> slice = start >= all.size() ? List.of() : all.subList(start, end);
        Page<UserResponse> paged = new PageImpl<>(slice, pageable, all.size());
        return PaginatedResponse.fromPage(paged);
    }

    @Transactional(readOnly = true)
    public List<TaskResponse> getProjectTasks(Long projectId) {
        requireId(projectId, "projectId");
        if (!projectRepository.existsById(projectId)) {
            throw new ResourceNotFoundException("Project", "id", projectId);
        }
        log.debug("Listing tasks for project {}", projectId);
        return taskRepository.findByProjectIdOrderByPriorityDescDueDateAsc(projectId).stream()
                .map(EntityMapper::toTaskResponse)
                .toList();
    }

    public void archiveProject(Long id) {
        requireId(id, "project id");
        log.info("Archiving project id={}", id);
        Project p = projectRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", id));
        p.setIsActive(false);
        projectRepository.save(p);
    }

    private ProjectResponse mapProject(Project p) {
        int members = p.getMembers() == null ? 0 : p.getMembers().size();
        long tasks = taskRepository.countByProjectId(p.getId());
        return EntityMapper.toProjectResponse(p, members, tasks);
    }

    private void assertProjectMember(Project p, Long userId) {
        if (p.getOwner() != null && p.getOwner().getId().equals(userId)) {
            return;
        }
        if (p.getMembers().stream().anyMatch(m -> m.getId().equals(userId))) {
            return;
        }
        throw new AccessDeniedException("You must be a member of this project");
    }

    private void assertOwnerOrAdmin(Project p, Long userId, boolean isAdmin) {
        if (isAdmin) {
            return;
        }
        if (p.getOwner() != null && p.getOwner().getId().equals(userId)) {
            return;
        }
        throw new AccessDeniedException("Only the project owner or an admin may perform this action");
    }

    private static void requireId(Long id, String label) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Invalid " + label);
        }
    }
}
