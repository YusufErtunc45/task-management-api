package com.taskmanagement.scheduler;

import com.taskmanagement.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Permanently removes tasks that were soft-deleted longer than the retention period.
 */
@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "app.scheduler.cleanup-enabled", havingValue = "true", matchIfMissing = true)
public class TaskCleanupScheduler {

    private final TaskRepository taskRepository;

    @Value("${app.scheduler.soft-delete-retention-days:90}")
    private int retentionDays;

    @Scheduled(cron = "${app.scheduler.cleanup-cron:0 0 3 * * *}")
    @Transactional
    public void purgeExpiredSoftDeletedTasks() {
        LocalDateTime cutoff = LocalDateTime.now().minusDays(retentionDays);
        int removed = taskRepository.hardDeleteSoftDeletedBefore(cutoff);
        if (removed > 0) {
            log.info("Cleanup job: hard-deleted {} soft-deleted task row(s) with deleted_at before {}", removed, cutoff);
        }
    }
}
