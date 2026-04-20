package com.taskmanagement.service;

import com.taskmanagement.dto.request.CreateProjectRequest;
import com.taskmanagement.dto.request.UpdateProjectRequest;
import com.taskmanagement.dto.response.PaginatedResponse;
import com.taskmanagement.dto.response.ProjectResponse;
import com.taskmanagement.dto.response.TaskResponse;
import com.taskmanagement.dto.response.UserResponse;
import com.taskmanagement.entity.Project;
import com.taskmanagement.entity.Task;
import com.taskmanagement.entity.TaskPriority;
import com.taskmanagement.entity.TaskStatus;
import com.taskmanagement.entity.User;
import com.taskmanagement.exception.DuplicateResourceException;
import com.taskmanagement.exception.OperationNotAllowedException;
import com.taskmanagement.exception.ResourceNotFoundException;
import com.taskmanagement.repository.ProjectRepository;
import com.taskmanagement.repository.TaskRepository;
import com.taskmanagement.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    @Mock
    private ProjectRepository projectRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private ProjectService projectService;

    private User owner;
    private User member;
    private User other;
    private Project project;

    @BeforeEach
    void setUp() {
        owner = new User();
        owner.setId(1L);
        owner.setUsername("owner");

        member = new User();
        member.setId(2L);
        member.setUsername("member");

        other = new User();
        other.setId(99L);
        other.setUsername("other");

        project = new Project();
        project.setId(10L);
        project.setName("P");
        project.setDescription("D");
        project.setOwner(owner);
        project.setMembers(new ArrayList<>(List.of(member)));
        project.setIsActive(true);
    }

    @Test
    void createProject_success_setsOwnerAndActive() {
        CreateProjectRequest req = CreateProjectRequest.builder()
                .name("  New Project  ")
                .description("desc")
                .build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> {
            Project p = inv.getArgument(0);
            p.setId(55L);
            return p;
        });
        when(taskRepository.countByProjectId(55L)).thenReturn(0L);

        ProjectResponse res = projectService.createProject(req, 1L);

        assertThat(res.id()).isEqualTo(55L);
        assertThat(res.name()).isEqualTo("New Project");
        assertThat(res.owner()).isNotNull();
        assertThat(res.owner().id()).isEqualTo(1L);
        assertThat(res.isActive()).isTrue();
    }

    @Test
    void getProjectByIdForUser_nonMemberDenied() {
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));

        assertThatThrownBy(() -> projectService.getProjectByIdForUser(10L, other.getId(), false))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void getProjectByIdForUser_memberAllowed() {
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(taskRepository.countByProjectId(10L)).thenReturn(15L);

        ProjectResponse res = projectService.getProjectByIdForUser(10L, member.getId(), false);

        assertThat(res.id()).isEqualTo(10L);
        assertThat(res.tasksCount()).isEqualTo(15);
    }

    @Test
    void getProjectsForUserPage_userMissing_throwsNotFound() {
        when(userRepository.existsById(1L)).thenReturn(false);
        assertThatThrownBy(() -> projectService.getProjectsForUserPage(1L, null, 0, 10, "createdAt,desc"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getProjectsForUserPage_success_mapsPage() {
        when(userRepository.existsById(1L)).thenReturn(true);
        Pageable pageable = PageRequest.of(0, 10);
        when(projectRepository.findAccessibleForUser(eq(1L), eq(true), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(project), pageable, 1));
        when(taskRepository.countByProjectId(10L)).thenReturn(3L);

        PaginatedResponse<ProjectResponse> res = projectService.getProjectsForUserPage(1L, true, 0, 10, "createdAt,desc");

        assertThat(res.getTotalElements()).isEqualTo(1);
        assertThat(res.getContent()).hasSize(1);
        assertThat(res.getContent().get(0).id()).isEqualTo(10L);
    }

    @Test
    void updateProjectForUser_nonOwnerNonAdmin_denied() {
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));

        UpdateProjectRequest req = UpdateProjectRequest.builder().name("X").build();
        assertThatThrownBy(() -> projectService.updateProjectForUser(10L, req, member.getId(), false))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void updateProjectForUser_owner_canUpdate() {
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));
        when(taskRepository.countByProjectId(10L)).thenReturn(0L);

        UpdateProjectRequest req = UpdateProjectRequest.builder().name("  Updated ").isActive(false).build();
        ProjectResponse res = projectService.updateProjectForUser(10L, req, owner.getId(), false);

        assertThat(res.name()).isEqualTo("Updated");
        assertThat(res.isActive()).isFalse();
    }

    @Test
    void deleteProjectForUser_owner_softDeletes() {
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(projectRepository.softDeleteById(10L)).thenReturn(1);

        projectService.deleteProjectForUser(10L, owner.getId(), false);

        verify(projectRepository).softDeleteById(10L);
    }

    @Test
    void restoreSoftDeletedProject_adminPath_returnsProject() {
        when(projectRepository.restoreSoftDeletedById(10L)).thenReturn(1);
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(taskRepository.countByProjectId(10L)).thenReturn(0L);

        ProjectResponse res = projectService.restoreSoftDeletedProject(10L);

        assertThat(res.id()).isEqualTo(10L);
        verify(projectRepository).restoreSoftDeletedById(10L);
    }

    @Test
    void addMember_ownerAddsMember_success() {
        User newMember = new User();
        newMember.setId(3L);
        newMember.setUsername("new");

        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(userRepository.findById(3L)).thenReturn(Optional.of(newMember));

        projectService.addMemberToProjectForActor(10L, 3L, owner.getId(), false);

        assertThat(project.getMembers()).anyMatch(u -> u.getId().equals(3L));
        verify(projectRepository).save(project);
    }

    @Test
    void addMember_duplicate_throws() {
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(userRepository.findById(2L)).thenReturn(Optional.of(member));

        assertThatThrownBy(() -> projectService.addMemberToProject(10L, 2L))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void removeMember_ownerCannotBeRemoved() {
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));

        assertThatThrownBy(() -> projectService.removeMemberFromProject(10L, owner.getId()))
                .isInstanceOf(OperationNotAllowedException.class);
    }

    @Test
    void getProjectMembersForUser_memberSeesPaged() {
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        // mapProjectMembers calls getProjectMembers -> findById again
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));

        PaginatedResponse<UserResponse> res = projectService.getProjectMembersForUser(10L, member.getId(), false, 0, 1, "username,asc");

        assertThat(res.getTotalElements()).isGreaterThanOrEqualTo(1);
        assertThat(res.getContent()).hasSize(1);
    }

    @Test
    void getProjectMembersForUser_nonMemberDenied() {
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));

        assertThatThrownBy(() -> projectService.getProjectMembersForUser(10L, other.getId(), false, 0, 10, "username,asc"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void getProjectById_success() {
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(taskRepository.countByProjectId(10L)).thenReturn(0L);
        ProjectResponse res = projectService.getProjectById(10L);
        assertThat(res.id()).isEqualTo(10L);
    }

    @Test
    void getProjectsByUserId_success_mergesOwnedAndMember() {
        Project owned = new Project();
        owned.setId(20L);
        owned.setName("Owned");
        owned.setOwner(owner);
        owned.setMembers(new ArrayList<>());
        owned.setIsActive(true);
        when(userRepository.existsById(1L)).thenReturn(true);
        when(userRepository.getReferenceById(1L)).thenReturn(owner);
        when(projectRepository.findByOwnerId(1L)).thenReturn(List.of(owned));
        when(projectRepository.findByMembersContains(owner)).thenReturn(List.of(project));

        List<ProjectResponse> list = projectService.getProjectsByUserId(1L);

        assertThat(list).extracting(ProjectResponse::id).containsExactlyInAnyOrder(20L, 10L);
    }

    @Test
    void getAllProjects_maps() {
        when(projectRepository.findAll()).thenReturn(List.of(project));
        when(taskRepository.countByProjectId(10L)).thenReturn(0L);
        assertThat(projectService.getAllProjects()).hasSize(1);
    }

    @Test
    void getProjectTasks_success() {
        Task t = new Task();
        t.setId(1L);
        t.setTitle("T");
        t.setProject(project);
        t.setCreator(owner);
        t.setPriority(TaskPriority.MEDIUM);
        t.setStatus(TaskStatus.TODO);
        when(projectRepository.existsById(10L)).thenReturn(true);
        when(taskRepository.findByProjectIdOrderByPriorityDescDueDateAsc(10L)).thenReturn(List.of(t));

        List<TaskResponse> tasks = projectService.getProjectTasks(10L);

        assertThat(tasks).hasSize(1);
    }

    @Test
    void archiveProject_success() {
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        projectService.archiveProject(10L);

        assertThat(project.getIsActive()).isFalse();
    }

    @Test
    void updateProject_success() {
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));
        when(taskRepository.countByProjectId(10L)).thenReturn(0L);

        ProjectResponse res = projectService.updateProject(10L, UpdateProjectRequest.builder().name(" X ").build());

        assertThat(res.name()).isEqualTo("X");
    }

    @Test
    void deleteProject_success() {
        when(projectRepository.existsById(10L)).thenReturn(true);
        when(projectRepository.softDeleteById(10L)).thenReturn(1);
        projectService.deleteProject(10L);
        verify(projectRepository).softDeleteById(10L);
    }

    @Test
    void deleteProjectForUser_admin_softDeletes() {
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        when(projectRepository.softDeleteById(10L)).thenReturn(1);
        projectService.deleteProjectForUser(10L, other.getId(), true);
        verify(projectRepository).softDeleteById(10L);
    }

    @Test
    void restoreSoftDeletedProject_notFound_throws() {
        when(projectRepository.restoreSoftDeletedById(10L)).thenReturn(0);
        assertThatThrownBy(() -> projectService.restoreSoftDeletedProject(10L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createProject_nullName_throws() {
        assertThatThrownBy(() -> projectService.createProject(null, 1L))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void removeMemberFromProjectForActor_owner_success() {
        when(projectRepository.findById(10L)).thenReturn(Optional.of(project));
        projectService.removeMemberFromProjectForActor(10L, 2L, owner.getId(), false);
        verify(projectRepository).save(project);
    }
}

