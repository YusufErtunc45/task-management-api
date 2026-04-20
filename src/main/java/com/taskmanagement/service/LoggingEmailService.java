package com.taskmanagement.service;

import com.taskmanagement.entity.Task;
import com.taskmanagement.entity.User;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

/**
 * Development-friendly email sink: logs only (no SMTP required).
 */
@Service
@Primary
@Slf4j
public class LoggingEmailService implements EmailService {

    @Value("${app.mail.from:noreply@taskmanagement.local}")
    private String from;

    @Override
    public void sendRegistrationEmail(User user, String verificationLink) {
        log.info("[email] from={} to={} subject=Welcome link={}",
                from, user.getEmail(), verificationLink != null ? "(set)" : "none");
    }

    @Override
    public void sendTaskAssignmentEmail(Task task, User assignee) {
        log.info("[email] from={} to={} subject=Task assigned: taskId={} title={}",
                from, assignee.getEmail(), task.getId(), task.getTitle());
    }

    @Override
    public void sendTaskDueReminderEmail(Task task) {
        String to = task.getAssignedTo() != null ? task.getAssignedTo().getEmail() : "unassigned";
        log.info("[email] from={} to={} subject=Due soon: taskId={} due={}",
                from, to, task.getId(), task.getDueDate());
    }

    @Override
    public void sendPasswordResetEmail(User user, String resetLink) {
        log.info("[email] from={} to={} subject=Password reset link={}",
                from, user.getEmail(), resetLink != null ? "(set)" : "none");
    }
}
