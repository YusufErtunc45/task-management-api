package com.taskmanagement.service;

import com.taskmanagement.dto.request.UpdateUserRequest;
import com.taskmanagement.dto.response.PaginatedResponse;
import com.taskmanagement.dto.response.UserResponse;
import com.taskmanagement.entity.Project;
import com.taskmanagement.entity.Role;
import com.taskmanagement.entity.User;
import com.taskmanagement.exception.BadRequestException;
import com.taskmanagement.exception.DuplicateResourceException;
import com.taskmanagement.exception.OperationNotAllowedException;
import com.taskmanagement.exception.ResourceNotFoundException;
import com.taskmanagement.exception.UnauthorizedException;
import com.taskmanagement.repository.ProjectRepository;
import com.taskmanagement.repository.UserRepository;
import com.taskmanagement.util.EntityMapper;
import com.taskmanagement.util.PaginationUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * User lifecycle and profile operations.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(isolation = Isolation.READ_COMMITTED)
public class UserService {

    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {
        requireId(id, "user id");
        log.debug("Fetching user id={}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));
        return EntityMapper.toUserResponse(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getUserByIdForViewer(Long id, Long viewerId, boolean isAdmin) {
        requireId(id, "user id");
        if (!isAdmin && !id.equals(viewerId)) {
            throw new AccessDeniedException("You may only view your own profile unless you are an admin");
        }
        return getUserById(id);
    }

    @Transactional(readOnly = true)
    public PaginatedResponse<UserResponse> listUsersFiltered(
            Role role,
            Boolean isActive,
            int page,
            int size,
            String sort) {
        Pageable pageable = PaginationUtil.createPageable(page, size, sort);
        Page<User> result = userRepository.findFiltered(role, isActive, pageable);
        return PaginatedResponse.fromPage(result.map(EntityMapper::toUserResponse));
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        log.debug("Listing all users");
        return userRepository.findAll().stream().map(EntityMapper::toUserResponse).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse getUserByUsername(String username) {
        if (!StringUtils.hasText(username)) {
            throw new ResourceNotFoundException("User", "username", username);
        }
        log.debug("Fetching user by username={}", username);
        User user = userRepository.findByUsername(username.trim())
                .orElseThrow(() -> new ResourceNotFoundException("User", "username", username));
        return EntityMapper.toUserResponse(user);
    }

    @Transactional(readOnly = true)
    public UserResponse getUserByEmail(String email) {
        if (!StringUtils.hasText(email)) {
            throw new ResourceNotFoundException("User", "email", email);
        }
        log.debug("Fetching user by email={}", email);
        User user = userRepository.findByEmail(email.trim())
                .orElseThrow(() -> new ResourceNotFoundException("User", "email", email));
        return EntityMapper.toUserResponse(user);
    }

    public void deleteUser(Long id) {
        requireId(id, "user id");
        log.info("Deleting user id={}", id);
        if (!userRepository.existsById(id)) {
            throw new ResourceNotFoundException("User", "id", id);
        }
        userRepository.deleteById(id);
    }

    public UserResponse deactivateUser(Long id) {
        requireId(id, "user id");
        log.info("Deactivating user id={}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));
        user.setIsActive(false);
        return EntityMapper.toUserResponse(userRepository.save(user));
    }

    public UserResponse activateUser(Long id) {
        requireId(id, "user id");
        log.info("Activating user id={}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));
        user.setIsActive(true);
        return EntityMapper.toUserResponse(userRepository.save(user));
    }

    public UserResponse updateUserProfileForActor(Long id, UpdateUserRequest request, Long actorId, boolean isAdmin) {
        requireId(id, "user id");
        if (request == null) {
            throw new IllegalArgumentException("request must not be null");
        }
        if (!isAdmin && !id.equals(actorId)) {
            throw new AccessDeniedException("You may only update your own profile unless you are an admin");
        }
        return updateUserProfile(id, request);
    }

    public UserResponse updateUserProfile(Long id, UpdateUserRequest request) {
        requireId(id, "user id");
        if (request == null) {
            throw new IllegalArgumentException("request must not be null");
        }
        log.info("Updating profile for user id={}", id);
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));
        if (StringUtils.hasText(request.getEmail()) && !request.getEmail().equalsIgnoreCase(user.getEmail())) {
            if (userRepository.existsByEmail(request.getEmail().trim())) {
                throw new DuplicateResourceException("Email already in use: " + request.getEmail());
            }
            user.setEmail(request.getEmail().trim());
        }
        if (request.getFirstName() != null) {
            user.setFirstName(request.getFirstName());
        }
        if (request.getLastName() != null) {
            user.setLastName(request.getLastName());
        }
        if (StringUtils.hasText(request.getNewPassword())) {
            if (!StringUtils.hasText(request.getCurrentPassword())) {
                throw new BadRequestException("Current password is required to change password");
            }
            if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
                throw new UnauthorizedException("Current password is incorrect");
            }
            user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        }
        return EntityMapper.toUserResponse(userRepository.save(user));
    }

    public UserResponse updateUserRole(Long id, Role newRole) {
        requireId(id, "user id");
        if (newRole == null) {
            throw new IllegalArgumentException("role required");
        }
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", id));
        log.info("Role change for user {} -> {}", id, newRole);
        user.setRole(newRole);
        return EntityMapper.toUserResponse(userRepository.save(user));
    }

    public void assignUserToProject(Long userId, Long projectId) {
        requireId(userId, "userId");
        requireId(projectId, "projectId");
        log.info("Adding user {} to project {}", userId, projectId);
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", projectId));
        if (project.getOwner() != null && project.getOwner().getId().equals(userId)) {
            throw new DuplicateResourceException("Project owner is already associated with the project");
        }
        if (project.getMembers().stream().anyMatch(m -> m.getId().equals(userId))) {
            throw new DuplicateResourceException("User is already a project member");
        }
        project.getMembers().add(user);
        projectRepository.save(project);
    }

    public void removeUserFromProject(Long userId, Long projectId) {
        requireId(userId, "userId");
        requireId(projectId, "projectId");
        log.info("Removing user {} from project {}", userId, projectId);
        Project project = projectRepository.findById(projectId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", projectId));
        if (project.getOwner() != null && project.getOwner().getId().equals(userId)) {
            throw new OperationNotAllowedException("Cannot remove the project owner from the project; transfer ownership first");
        }
        boolean removed = project.getMembers().removeIf(m -> m.getId().equals(userId));
        if (!removed) {
            throw new ResourceNotFoundException("User is not a member of project " + projectId);
        }
        projectRepository.save(project);
    }

    private static void requireId(Long id, String label) {
        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Invalid " + label);
        }
    }
}
