package com.taskmanagement.service;

import com.taskmanagement.entity.Task;
import com.taskmanagement.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;

class LoggingEmailServiceTest {

    private LoggingEmailService emailService;

    @BeforeEach
    void setUp() {
        emailService = new LoggingEmailService();
        ReflectionTestUtils.setField(emailService, "from", "noreply@test.local");
    }

    @Test
    void sendRegistrationEmail_allBranches() {
        User u = new User();
        u.setEmail("u@test.local");
        emailService.sendRegistrationEmail(u, null);
        emailService.sendRegistrationEmail(u, "https://verify");
    }

    @Test
    void sendTaskAssignmentEmail_invoked() {
        Task task = new Task();
        task.setId(1L);
        task.setTitle("T");
        User assignee = new User();
        assignee.setEmail("a@test.local");
        emailService.sendTaskAssignmentEmail(task, assignee);
    }

    @Test
    void sendTaskDueReminderEmail_assignedAndUnassigned() {
        Task unassigned = new Task();
        unassigned.setId(2L);
        unassigned.setAssignedTo(null);
        unassigned.setDueDate(LocalDateTime.now());
        emailService.sendTaskDueReminderEmail(unassigned);

        User assignee = new User();
        assignee.setEmail("x@test.local");
        Task assigned = new Task();
        assigned.setId(3L);
        assigned.setAssignedTo(assignee);
        assigned.setDueDate(LocalDateTime.now());
        emailService.sendTaskDueReminderEmail(assigned);
    }

    @Test
    void sendPasswordResetEmail_allBranches() {
        User u = new User();
        u.setEmail("u@test.local");
        emailService.sendPasswordResetEmail(u, null);
        emailService.sendPasswordResetEmail(u, "https://reset");
    }
}
