package com.taskmanagement.scheduler;

import com.taskmanagement.entity.Task;
import com.taskmanagement.repository.TaskRepository;
import com.taskmanagement.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Sends due-date reminders (uses {@link EmailService}; default implementation logs only).
 */
@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "app.scheduler.reminder-enabled", havingValue = "true", matchIfMissing = true)
public class TaskReminderScheduler {

    private final TaskRepository taskRepository;
    private final EmailService emailService;

    /**
     * Tasks due between now and 48 hours ahead (covers “today / tomorrow” style windows).
     */
    @Scheduled(cron = "${app.scheduler.due-reminder-cron:0 0 9 * * *}")
    @Transactional(readOnly = true)
    public void remindUpcomingDueDates() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime horizon = now.plusHours(48);
        List<Task> dueSoon = taskRepository.findByDueDateBetween(now, horizon);
        log.info("Due-reminder job: {} tasks between {} and {}", dueSoon.size(), now, horizon);
        for (Task t : dueSoon) {
            if (t.getAssignedTo() == null || t.getStatus().name().equals("DONE")) {
                continue;
            }
            emailService.sendTaskDueReminderEmail(t);
        }
    }
}
