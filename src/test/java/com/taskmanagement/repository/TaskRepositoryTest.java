package com.taskmanagement.repository;

import com.taskmanagement.entity.Project;
import com.taskmanagement.entity.Role;
import com.taskmanagement.entity.Task;
import com.taskmanagement.entity.TaskPriority;
import com.taskmanagement.entity.TaskStatus;
import com.taskmanagement.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.TestPropertySource;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@TestPropertySource(properties = {
        // keep repo tests deterministic (no sample data.sql)
        "spring.sql.init.mode=never"
})
class TaskRepositoryTest {

    @Autowired
    private TaskRepository taskRepository;
    @Autowired
    private ProjectRepository projectRepository;
    @Autowired
    private UserRepository userRepository;

    private User owner;
    private User member;
    private User other;
    private Project project;

    @BeforeEach
    void setUp() {
        owner = userRepository.save(user("owner", "owner@example.com", Role.USER));
        member = userRepository.save(user("member", "member@example.com", Role.USER));
        other = userRepository.save(user("other", "other@example.com", Role.USER));

        project = new Project();
        project.setName("Proj");
        project.setDescription("D");
        project.setOwner(owner);
        project.setMembers(List.of(member));
        project.setIsActive(true);
        project = projectRepository.save(project);

        Task t1 = task("Fix bug", "urgent", TaskStatus.TODO, TaskPriority.HIGH, project, owner, member, LocalDateTime.now().plusDays(2));
        Task t2 = task("Write docs", "manual", TaskStatus.DONE, TaskPriority.LOW, project, owner, null, LocalDateTime.now().plusDays(10));
        taskRepository.saveAll(List.of(t1, t2));
    }

    @Test
    void findByProjectWithFilters_filtersByStatusAndPriority() {
        Page<Task> page = taskRepository.findByProjectWithFilters(
                project.getId(),
                TaskStatus.TODO,
                TaskPriority.HIGH,
                null,
                null,
                PageRequest.of(0, 10)
        );

        assertThat(page.getTotalElements()).isEqualTo(1);
        assertThat(page.getContent().get(0).getTitle()).isEqualTo("Fix bug");
    }

    @Test
    void findByProjectWithFilters_dueDateRange_excludesOutsideRange() {
        Task t1 = taskRepository.findByTitleContainingIgnoreCase("Fix bug").get(0);
        Task t2 = taskRepository.findByTitleContainingIgnoreCase("Write docs").get(0);
        LocalDateTime from = t1.getDueDate().minusDays(1);
        LocalDateTime to = t1.getDueDate().plusDays(1);

        Page<Task> page = taskRepository.findByProjectWithFilters(
                project.getId(), null, null, from, to, PageRequest.of(0, 10));

        assertThat(page.getTotalElements()).isEqualTo(1);
        assertThat(page.getContent().get(0).getId()).isEqualTo(t1.getId());
        assertThat(page.getContent()).noneMatch(t -> t.getId().equals(t2.getId()));
    }

    @Test
    void searchAll_matchesTitleOrDescription() {
        Page<Task> page = taskRepository.searchAll(
                "docs",
                null,
                null,
                project.getId(),
                null,
                null,
                PageRequest.of(0, 10)
        );

        assertThat(page.getTotalElements()).isEqualTo(1);
        assertThat(page.getContent().get(0).getTitle()).isEqualTo("Write docs");
    }

    @Test
    void searchVisibleToUser_limitsToAccessibleProjects() {
        Project otherProject = new Project();
        otherProject.setName("OtherProj");
        otherProject.setOwner(other);
        otherProject.setIsActive(true);
        otherProject = projectRepository.save(otherProject);
        taskRepository.save(task("Hidden", "x", TaskStatus.TODO, TaskPriority.MEDIUM, otherProject, other, null, null));

        Page<Task> memberView = taskRepository.searchVisibleToUser(
                member.getId(),
                null,
                null,
                null,
                null,
                null,
                null,
                PageRequest.of(0, 50)
        );

        assertThat(memberView.getContent()).extracting(Task::getTitle).contains("Fix bug", "Write docs");
        assertThat(memberView.getContent()).extracting(Task::getTitle).doesNotContain("Hidden");
    }

    @Test
    void softDeleteById_hidesTaskViaSqlRestriction() {
        Task toDelete = taskRepository.findByTitleContainingIgnoreCase("docs").get(0);
        int updated = taskRepository.softDeleteById(toDelete.getId());
        assertThat(updated).isEqualTo(1);

        // @SQLRestriction hides deleted rows from normal findById/findAll
        assertThat(taskRepository.findById(toDelete.getId())).isEmpty();
        assertThat(taskRepository.findAll()).extracting(Task::getTitle).doesNotContain("Write docs");
    }

    @Test
    void restoreSoftDeletedById_makesTaskVisibleAgain() {
        Task toDelete = taskRepository.findByTitleContainingIgnoreCase("docs").get(0);
        taskRepository.softDeleteById(toDelete.getId());
        assertThat(taskRepository.findById(toDelete.getId())).isEmpty();

        int restored = taskRepository.restoreSoftDeletedById(toDelete.getId());
        assertThat(restored).isEqualTo(1);
        assertThat(taskRepository.findById(toDelete.getId())).isPresent();
    }

    private static User user(String username, String email, Role role) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPassword("$bcrypt");
        u.setFirstName("F");
        u.setLastName("L");
        u.setRole(role);
        u.setIsActive(true);
        return u;
    }

    private static Task task(String title, String desc, TaskStatus status, TaskPriority priority,
                             Project project, User creator, User assignedTo, LocalDateTime due) {
        Task t = new Task();
        t.setTitle(title);
        t.setDescription(desc);
        t.setStatus(status);
        t.setPriority(priority);
        t.setProject(project);
        t.setCreator(creator);
        t.setAssignedTo(assignedTo);
        t.setDueDate(due);
        return t;
    }
}

