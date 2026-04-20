package com.taskmanagement.service;

import com.taskmanagement.dto.request.UpdateUserRequest;
import com.taskmanagement.dto.response.PaginatedResponse;
import com.taskmanagement.dto.response.UserResponse;
import com.taskmanagement.entity.Project;
import com.taskmanagement.entity.Role;
import com.taskmanagement.entity.User;
import com.taskmanagement.exception.BadRequestException;
import com.taskmanagement.exception.DuplicateResourceException;
import com.taskmanagement.exception.ResourceNotFoundException;
import com.taskmanagement.exception.UnauthorizedException;
import com.taskmanagement.repository.ProjectRepository;
import com.taskmanagement.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private User user;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(2L);
        user.setUsername("jdoe");
        user.setEmail("john.doe@example.com");
        user.setPassword("$bcrypt");
        user.setRole(Role.USER);
        user.setIsActive(true);
    }

    @Test
    void getUserByIdForViewer_selfAllowed() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        UserResponse res = userService.getUserByIdForViewer(2L, 2L, false);
        assertThat(res.username()).isEqualTo("jdoe");
    }

    @Test
    void getUserByIdForViewer_otherDeniedWhenNotAdmin() {
        assertThatThrownBy(() -> userService.getUserByIdForViewer(2L, 1L, false))
                .isInstanceOf(AccessDeniedException.class);
        verify(userRepository, never()).findById(any());
    }

    @Test
    void getUserByIdForViewer_adminAllowed() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        UserResponse res = userService.getUserByIdForViewer(2L, 1L, true);
        assertThat(res.email()).isEqualTo("john.doe@example.com");
    }

    @Test
    void listUsersFiltered_mapsPage() {
        when(userRepository.findFiltered(eq(Role.USER), eq(true), any()))
                .thenReturn(new PageImpl<>(List.of(user), PageRequest.of(0, 10), 1));

        PaginatedResponse<UserResponse> res = userService.listUsersFiltered(Role.USER, true, 0, 10, "username,asc");

        assertThat(res.getTotalElements()).isEqualTo(1);
        assertThat(res.getContent()).hasSize(1);
        assertThat(res.getContent().get(0).username()).isEqualTo("jdoe");
    }

    @Test
    void updateUserProfileForActor_deniedWhenNotSelfNorAdmin() {
        UpdateUserRequest req = UpdateUserRequest.builder().firstName("X").build();
        assertThatThrownBy(() -> userService.updateUserProfileForActor(2L, req, 1L, false))
                .isInstanceOf(AccessDeniedException.class);
        verify(userRepository, never()).findById(any());
    }

    @Test
    void updateUserProfile_emailChangeDuplicate_throws() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        when(userRepository.existsByEmail("dup@example.com")).thenReturn(true);

        UpdateUserRequest req = UpdateUserRequest.builder().email("dup@example.com").build();

        assertThatThrownBy(() -> userService.updateUserProfileForActor(2L, req, 2L, false))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void updateUserProfile_passwordChange_requiresCurrentPassword() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        UpdateUserRequest req = UpdateUserRequest.builder().newPassword("New123!@").build();

        assertThatThrownBy(() -> userService.updateUserProfileForActor(2L, req, 2L, false))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void updateUserProfile_passwordChange_wrongCurrentPassword_throwsUnauthorized() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "$bcrypt")).thenReturn(false);
        UpdateUserRequest req = UpdateUserRequest.builder()
                .currentPassword("wrong")
                .newPassword("New123!@")
                .build();

        assertThatThrownBy(() -> userService.updateUserProfileForActor(2L, req, 2L, false))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void updateUserProfile_passwordChange_success() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("old", "$bcrypt")).thenReturn(true);
        when(passwordEncoder.encode("New123!@")).thenReturn("$newHash");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UpdateUserRequest req = UpdateUserRequest.builder()
                .currentPassword("old")
                .newPassword("New123!@")
                .build();

        UserResponse res = userService.updateUserProfileForActor(2L, req, 2L, false);

        assertThat(user.getPassword()).isEqualTo("$newHash");
        assertThat(res.id()).isEqualTo(2L);
    }

    @Test
    void updateUserRole_success() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse res = userService.updateUserRole(2L, Role.ADMIN);
        assertThat(res.role()).isEqualTo(Role.ADMIN);
    }

    @Test
    void deleteUser_missing_throwsNotFound() {
        when(userRepository.existsById(2L)).thenReturn(false);
        assertThatThrownBy(() -> userService.deleteUser(2L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getUserById_success() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        UserResponse res = userService.getUserById(2L);
        assertThat(res.id()).isEqualTo(2L);
    }

    @Test
    void getUserByEmail_blank_throwsNotFound() {
        assertThatThrownBy(() -> userService.getUserByEmail("  "))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(userRepository, never()).findByEmail(any());
    }

    @Test
    void getUserByEmail_success() {
        when(userRepository.findByEmail("john.doe@example.com")).thenReturn(Optional.of(user));
        UserResponse res = userService.getUserByEmail(" john.doe@example.com ");
        assertThat(res.email()).isEqualTo("john.doe@example.com");
    }

    @Test
    void getUserByUsername_blank_throws() {
        assertThatThrownBy(() -> userService.getUserByUsername(" "))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getUserByUsername_success() {
        when(userRepository.findByUsername("jdoe")).thenReturn(Optional.of(user));
        UserResponse res = userService.getUserByUsername(" jdoe ");
        assertThat(res.username()).isEqualTo("jdoe");
    }

    @Test
    void getAllUsers_mapsList() {
        when(userRepository.findAll()).thenReturn(List.of(user));
        assertThat(userService.getAllUsers()).hasSize(1);
    }

    @Test
    void deleteUser_success() {
        when(userRepository.existsById(2L)).thenReturn(true);
        userService.deleteUser(2L);
        verify(userRepository).deleteById(2L);
    }

    @Test
    void deactivateUser_success() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        UserResponse res = userService.deactivateUser(2L);
        assertThat(res.isActive()).isFalse();
    }

    @Test
    void activateUser_success() {
        user.setIsActive(false);
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        UserResponse res = userService.activateUser(2L);
        assertThat(res.isActive()).isTrue();
    }

    @Test
    void updateUserProfile_namesWithoutPassword() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        UpdateUserRequest req = UpdateUserRequest.builder()
                .firstName("Jane")
                .lastName("Doe")
                .build();
        UserResponse res = userService.updateUserProfile(2L, req);
        assertThat(res.id()).isEqualTo(2L);
    }

    @Test
    void updateUserProfileForActor_admin_updatesOtherUser() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        UpdateUserRequest req = UpdateUserRequest.builder().firstName("AdminSet").build();
        UserResponse res = userService.updateUserProfileForActor(2L, req, 99L, true);
        assertThat(res.id()).isEqualTo(2L);
    }

    @Test
    void updateUserRole_nullRole_throws() {
        assertThatThrownBy(() -> userService.updateUserRole(2L, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void assignUserToProject_success() {
        User owner = new User();
        owner.setId(1L);
        Project p = new Project();
        p.setId(10L);
        p.setOwner(owner);
        p.setMembers(new ArrayList<>());
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        when(projectRepository.findById(10L)).thenReturn(Optional.of(p));
        userService.assignUserToProject(2L, 10L);
        verify(projectRepository).save(p);
    }

    @Test
    void assignUserToProject_alreadyMember_throws() {
        User owner = new User();
        owner.setId(1L);
        Project p = new Project();
        p.setId(10L);
        p.setOwner(owner);
        p.setMembers(new ArrayList<>(List.of(user)));
        when(userRepository.findById(2L)).thenReturn(Optional.of(user));
        when(projectRepository.findById(10L)).thenReturn(Optional.of(p));
        assertThatThrownBy(() -> userService.assignUserToProject(2L, 10L))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void removeUserFromProject_success() {
        User owner = new User();
        owner.setId(1L);
        User other = new User();
        other.setId(3L);
        Project p = new Project();
        p.setId(10L);
        p.setOwner(owner);
        p.setMembers(new ArrayList<>(List.of(other)));
        when(projectRepository.findById(10L)).thenReturn(Optional.of(p));
        userService.removeUserFromProject(3L, 10L);
        verify(projectRepository).save(p);
    }

    @Test
    void removeUserFromProject_notMember_throws() {
        User owner = new User();
        owner.setId(1L);
        Project p = new Project();
        p.setId(10L);
        p.setOwner(owner);
        p.setMembers(new ArrayList<>());
        when(projectRepository.findById(10L)).thenReturn(Optional.of(p));
        assertThatThrownBy(() -> userService.removeUserFromProject(3L, 10L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}

