package com.taskmanagement.config;

import com.taskmanagement.entity.Role;
import com.taskmanagement.entity.User;
import com.taskmanagement.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Development seed: runs after JPA and {@code data.sql} (if enabled). If the database has no users
 * (e.g. {@code spring.sql.init.mode=never}), inserts baseline admin and demo accounts.
 */
@Component
@Profile("dev")
@Order(Integer.MAX_VALUE)
@RequiredArgsConstructor
@Slf4j
public class DevDataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        long count = userRepository.count();
        if (count > 0) {
            log.info("DevDataSeeder: skipped ({} user(s) present; H2 usually loads data.sql).", count);
            return;
        }
        log.warn("DevDataSeeder: no users — inserting baseline admin and jdoe (password: password).");
        User admin = new User();
        admin.setUsername("admin");
        admin.setEmail("admin@example.com");
        admin.setPassword(passwordEncoder.encode("password"));
        admin.setFirstName("System");
        admin.setLastName("Admin");
        admin.setRole(Role.ADMIN);
        admin.setIsActive(true);
        userRepository.save(admin);

        User jdoe = new User();
        jdoe.setUsername("jdoe");
        jdoe.setEmail("john.doe@example.com");
        jdoe.setPassword(passwordEncoder.encode("password"));
        jdoe.setFirstName("John");
        jdoe.setLastName("Doe");
        jdoe.setRole(Role.USER);
        jdoe.setIsActive(true);
        userRepository.save(jdoe);
    }
}
