package com.taskmanagement.service;

import com.taskmanagement.entity.Task;
import com.taskmanagement.repository.TaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * CSV export for project tasks (Phase 6 optional feature).
 */
@Service
@RequiredArgsConstructor
public class ExportService {

    private final TaskRepository taskRepository;

    @Transactional(readOnly = true)
    public byte[] exportProjectTasksToCsv(Long projectId) {
        List<Task> tasks = taskRepository.findByProjectIdOrderByPriorityDescDueDateAsc(projectId);
        StringBuilder sb = new StringBuilder();
        sb.append("id,title,status,priority,dueDate\n");
        for (Task t : tasks) {
            sb.append(t.getId()).append(',')
                    .append(csvEscape(t.getTitle())).append(',')
                    .append(t.getStatus()).append(',')
                    .append(t.getPriority()).append(',')
                    .append(t.getDueDate() != null ? t.getDueDate().toString() : "")
                    .append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String csvEscape(String raw) {
        if (raw == null) {
            return "";
        }
        String s = raw.replace("\"", "\"\"");
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            return "\"" + s + "\"";
        }
        return s;
    }
}
