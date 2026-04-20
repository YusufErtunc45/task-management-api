package com.taskmanagement.service;

import com.taskmanagement.entity.Project;
import com.taskmanagement.entity.Task;
import com.taskmanagement.entity.TaskPriority;
import com.taskmanagement.entity.TaskStatus;
import com.taskmanagement.entity.User;
import com.taskmanagement.repository.TaskRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExportServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @InjectMocks
    private ExportService exportService;

    @Test
    void exportProjectTasksToCsv_emptyProject_headerOnly() {
        when(taskRepository.findByProjectIdOrderByPriorityDescDueDateAsc(1L)).thenReturn(List.of());

        byte[] csv = exportService.exportProjectTasksToCsv(1L);

        assertThat(new String(csv, StandardCharsets.UTF_8)).isEqualTo("id,title,status,priority,dueDate\n");
    }

    @Test
    void exportProjectTasksToCsv_escapesCommaQuoteNewline_andNullDueDate() {
        User creator = new User();
        creator.setId(1L);
        Project project = new Project();
        project.setId(10L);

        Task t1 = new Task();
        t1.setId(5L);
        t1.setTitle("a,b");
        t1.setStatus(TaskStatus.IN_PROGRESS);
        t1.setPriority(TaskPriority.HIGH);
        t1.setProject(project);
        t1.setCreator(creator);
        t1.setDueDate(null);

        Task t2 = new Task();
        t2.setId(6L);
        t2.setTitle("say \"hi\"");
        t2.setStatus(TaskStatus.DONE);
        t2.setPriority(TaskPriority.LOW);
        t2.setProject(project);
        t2.setCreator(creator);
        t2.setDueDate(LocalDateTime.of(2026, 4, 1, 12, 0));

        when(taskRepository.findByProjectIdOrderByPriorityDescDueDateAsc(10L)).thenReturn(List.of(t1, t2));

        String out = new String(exportService.exportProjectTasksToCsv(10L), StandardCharsets.UTF_8);

        assertThat(out.lines())
                .containsExactly(
                        "id,title,status,priority,dueDate",
                        "5,\"a,b\",IN_PROGRESS,HIGH,",
                        "6,\"say \"\"hi\"\"\",DONE,LOW,2026-04-01T12:00");
    }
}
