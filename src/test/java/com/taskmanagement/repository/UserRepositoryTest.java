package com.taskmanagement.repository;

import com.taskmanagement.entity.Role;
import com.taskmanagement.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@TestPropertySource(properties = {
        "spring.sql.init.mode=never"
})
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void setUp() {
        userRepository.save(user("admin", "admin@example.com", Role.ADMIN, true));
        userRepository.save(user("u1", "u1@example.com", Role.USER, true));
        userRepository.save(user("u2", "u2@example.com", Role.USER, false));
    }

    @Test
    void findFiltered_byRoleAndActive() {
        Page<User> page = userRepository.findFiltered(Role.USER, true, PageRequest.of(0, 10));
        assertThat(page.getContent()).extracting(User::getUsername).containsExactly("u1");
    }

    @Test
    void findFiltered_activeNull_returnsBothActiveAndInactive() {
        Page<User> page = userRepository.findFiltered(Role.USER, null, PageRequest.of(0, 10));
        assertThat(page.getContent()).extracting(User::getUsername).contains("u1", "u2");
    }

    private static User user(String username, String email, Role role, boolean active) {
        User u = new User();
        u.setUsername(username);
        u.setEmail(email);
        u.setPassword("$bcrypt");
        u.setFirstName("F");
        u.setLastName("L");
        u.setRole(role);
        u.setIsActive(active);
        return u;
    }
}

