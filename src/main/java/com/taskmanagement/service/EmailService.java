package com.taskmanagement.service;

import com.taskmanagement.entity.Task;
import com.taskmanagement.entity.User;

/**
 * Outbound email (Phase 6.3). Replace implementation with SMTP-backed service in production.
 */
public interface EmailService {

    void sendRegistrationEmail(User user, String verificationLink);

    void sendTaskAssignmentEmail(Task task, User assignee);

    void sendTaskDueReminderEmail(Task task);

    void sendPasswordResetEmail(User user, String resetLink);
}
