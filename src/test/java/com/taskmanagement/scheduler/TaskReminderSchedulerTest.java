package com.taskmanagement.scheduler;

import com.taskmanagement.entity.Task;
import com.taskmanagement.entity.TaskStatus;
import com.taskmanagement.entity.User;
import com.taskmanagement.repository.TaskRepository;
import com.taskmanagement.service.EmailService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskReminderSchedulerTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private TaskReminderScheduler scheduler;

    @Test
    void remindUpcomingDueDates_emptyList_noEmails() {
        when(taskRepository.findByDueDateBetween(any(), any())).thenReturn(List.of());

        scheduler.remindUpcomingDueDates();

        verify(emailService, never()).sendTaskDueReminderEmail(any());
    }

    @Test
    void remindUpcomingDueDates_skipsUnassignedAndDone() {
        Task unassigned = new Task();
        unassigned.setId(1L);
        unassigned.setAssignedTo(null);
        unassigned.setStatus(TaskStatus.TODO);

        Task done = new Task();
        User u = new User();
        u.setId(2L);
        done.setId(2L);
        done.setAssignedTo(u);
        done.setStatus(TaskStatus.DONE);

        when(taskRepository.findByDueDateBetween(any(), any())).thenReturn(List.of(unassigned, done));

        scheduler.remindUpcomingDueDates();

        verify(emailService, never()).sendTaskDueReminderEmail(any());
    }

    @Test
    void remindUpcomingDueDates_sendsForAssignedNonDone() {
        User assignee = new User();
        assignee.setId(5L);
        assignee.setEmail("a@test.local");

        Task t = new Task();
        t.setId(3L);
        t.setAssignedTo(assignee);
        t.setStatus(TaskStatus.IN_PROGRESS);
        t.setDueDate(LocalDateTime.now().plusHours(10));

        when(taskRepository.findByDueDateBetween(any(), any())).thenReturn(List.of(t));

        scheduler.remindUpcomingDueDates();

        verify(emailService).sendTaskDueReminderEmail(t);
    }
}
