package com.taskmanagement.repository;

import com.taskmanagement.entity.Project;
import com.taskmanagement.entity.Role;
import com.taskmanagement.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.TestPropertySource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@TestPropertySource(properties = {
        "spring.sql.init.mode=never"
})
class ProjectRepositoryTest {

    @Autowired
    private ProjectRepository projectRepository;
    @Autowired
    private UserRepository userRepository;

    private User owner;
    private User member;
    private Project activeProject;
    private Project inactiveProject;

    @BeforeEach
    void setUp() {
        owner = userRepository.save(user("owner", "owner@example.com"));
        member = userRepository.save(user("member", "member@example.com"));

        activeProject = new Project();
        activeProject.setName("Active");
        activeProject.setOwner(owner);
        activeProject.setMembers(List.of(member));
        activeProject.setIsActive(true);
        activeProject = projectRepository.save(activeProject);

        inactiveProject = new Project();
        inactiveProject.setName("Inactive");
        inactiveProject.setOwner(owner);
        inactiveProject.setIsActive(false);
        inactiveProject = projectRepository.save(inactiveProject);
    }

    @Test
    void findAccessibleForUser_includesOwnerAndMemberProjects() {
        Page<Project> ownerPage = projectRepository.findAccessibleForUser(owner.getId(), null, PageRequest.of(0, 10));
        assertThat(ownerPage.getContent()).extracting(Project::getName).contains("Active", "Inactive");

        Page<Project> memberPage = projectRepository.findAccessibleForUser(member.getId(), null, PageRequest.of(0, 10));
        assertThat(memberPage.getContent()).extracting(Project::getName).contains("Active");
        assertThat(memberPage.getContent()).extracting(Project::getName).doesNotContain("Inactive");
    }

    @Test
    void findAccessibleForUser_activeFilter_applies() {
        Page<Project> onlyActive = projectRepository.findAccessibleForUser(owner.getId(), true, PageRequest.of(0, 10));
        assertThat(onlyActive.getContent()).extracting(Project::getName).containsExactly("Active");
    }

    private static User user(String username, String email) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPassword("$bcrypt");
        u.setFirstName("F");
        u.setLastName("L");
        u.setRole(Role.USER);
        u.setIsActive(true);
        return u;
    }
}

