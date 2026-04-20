package com.taskmanagement.scheduler;

import com.taskmanagement.repository.TaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskCleanupSchedulerTest {

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private TaskCleanupScheduler scheduler;

    @BeforeEach
    void setRetention() {
        ReflectionTestUtils.setField(scheduler, "retentionDays", 90);
    }

    @Test
    void purgeExpiredSoftDeletedTasks_removedZero_stillCallsRepository() {
        when(taskRepository.hardDeleteSoftDeletedBefore(any())).thenReturn(0);

        scheduler.purgeExpiredSoftDeletedTasks();

        verify(taskRepository).hardDeleteSoftDeletedBefore(any());
    }

    @Test
    void purgeExpiredSoftDeletedTasks_removedPositive() {
        when(taskRepository.hardDeleteSoftDeletedBefore(any())).thenReturn(2);

        scheduler.purgeExpiredSoftDeletedTasks();

        verify(taskRepository).hardDeleteSoftDeletedBefore(any());
    }
}
