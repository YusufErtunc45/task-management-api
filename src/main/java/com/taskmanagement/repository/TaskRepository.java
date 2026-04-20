package com.taskmanagement.repository;

import com.taskmanagement.entity.Task;
import com.taskmanagement.entity.TaskPriority;
import com.taskmanagement.entity.TaskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TaskRepository extends JpaRepository<Task, Long> {

    long countByProjectId(Long projectId);

    List<Task> findByProjectId(Long projectId);

    List<Task> findByStatus(TaskStatus status);

    List<Task> findByPriority(TaskPriority priority);

    List<Task> findByAssignedToId(Long userId);

    List<Task> findByProjectIdAndStatus(Long projectId, TaskStatus status);

    List<Task> findByDueDateBetween(LocalDateTime start, LocalDateTime end);

    List<Task> findByProjectIdOrderByPriorityDescDueDateAsc(Long projectId);

    List<Task> findByTitleContainingIgnoreCase(String title);

    @Query("SELECT t FROM Task t WHERE LOWER(t.title) LIKE LOWER(CONCAT('%', :q, '%')) OR LOWER(t.description) LIKE LOWER(CONCAT('%', :q, '%'))")
    List<Task> searchByKeyword(@Param("q") String q);

    @Query("""
            SELECT t FROM Task t WHERE t.project.id = :projectId
            AND (:status IS NULL OR t.status = :status)
            AND (:priority IS NULL OR t.priority = :priority)
            AND (:dueFrom IS NULL OR (t.dueDate IS NOT NULL AND t.dueDate >= :dueFrom))
            AND (:dueTo IS NULL OR (t.dueDate IS NOT NULL AND t.dueDate <= :dueTo))
            """)
    Page<Task> findByProjectWithFilters(
            @Param("projectId") Long projectId,
            @Param("status") TaskStatus status,
            @Param("priority") TaskPriority priority,
            @Param("dueFrom") LocalDateTime dueFrom,
            @Param("dueTo") LocalDateTime dueTo,
            Pageable pageable);

    @Query("""
            SELECT t FROM Task t WHERE
            (:q IS NULL OR :q = '' OR LOWER(t.title) LIKE LOWER(CONCAT('%', :q, '%'))
             OR LOWER(COALESCE(t.description, '')) LIKE LOWER(CONCAT('%', :q, '%')))
            AND (:status IS NULL OR t.status = :status)
            AND (:priority IS NULL OR t.priority = :priority)
            AND (:projectId IS NULL OR t.project.id = :projectId)
            AND (:dueFrom IS NULL OR (t.dueDate IS NOT NULL AND t.dueDate >= :dueFrom))
            AND (:dueTo IS NULL OR (t.dueDate IS NOT NULL AND t.dueDate <= :dueTo))
            """)
    Page<Task> searchAll(
            @Param("q") String q,
            @Param("status") TaskStatus status,
            @Param("priority") TaskPriority priority,
            @Param("projectId") Long projectId,
            @Param("dueFrom") LocalDateTime dueFrom,
            @Param("dueTo") LocalDateTime dueTo,
            Pageable pageable);

    @Query("""
            SELECT DISTINCT t FROM Task t JOIN t.project p LEFT JOIN p.members m
            WHERE (p.owner.id = :userId OR m.id = :userId)
            AND (:q IS NULL OR :q = '' OR LOWER(t.title) LIKE LOWER(CONCAT('%', :q, '%'))
             OR LOWER(COALESCE(t.description, '')) LIKE LOWER(CONCAT('%', :q, '%')))
            AND (:status IS NULL OR t.status = :status)
            AND (:priority IS NULL OR t.priority = :priority)
            AND (:projectId IS NULL OR p.id = :projectId)
            AND (:dueFrom IS NULL OR (t.dueDate IS NOT NULL AND t.dueDate >= :dueFrom))
            AND (:dueTo IS NULL OR (t.dueDate IS NOT NULL AND t.dueDate <= :dueTo))
            """)
    Page<Task> searchVisibleToUser(
            @Param("userId") Long userId,
            @Param("q") String q,
            @Param("status") TaskStatus status,
            @Param("priority") TaskPriority priority,
            @Param("projectId") Long projectId,
            @Param("dueFrom") LocalDateTime dueFrom,
            @Param("dueTo") LocalDateTime dueTo,
            Pageable pageable);

    @Query("""
            SELECT t FROM Task t WHERE t.assignedTo.id = :userId
            AND (:status IS NULL OR t.status = :status)
            AND (:priority IS NULL OR t.priority = :priority)
            AND (:dueFrom IS NULL OR (t.dueDate IS NOT NULL AND t.dueDate >= :dueFrom))
            AND (:dueTo IS NULL OR (t.dueDate IS NOT NULL AND t.dueDate <= :dueTo))
            """)
    Page<Task> findAssignedToUserFiltered(
            @Param("userId") Long userId,
            @Param("status") TaskStatus status,
            @Param("priority") TaskPriority priority,
            @Param("dueFrom") LocalDateTime dueFrom,
            @Param("dueTo") LocalDateTime dueTo,
            Pageable pageable);

    @Modifying(clearAutomatically = true)
    @Query(value = "UPDATE tasks SET deleted = true, deleted_at = CURRENT_TIMESTAMP WHERE id = :id AND deleted = false", nativeQuery = true)
    int softDeleteById(@Param("id") Long id);

    @Modifying(clearAutomatically = true)
    @Query(value = "UPDATE tasks SET deleted = false, deleted_at = NULL WHERE id = :id AND deleted = true", nativeQuery = true)
    int restoreSoftDeletedById(@Param("id") Long id);

    @Modifying
    @Query(value = "DELETE FROM tasks WHERE deleted = true AND deleted_at IS NOT NULL AND deleted_at < :before", nativeQuery = true)
    int hardDeleteSoftDeletedBefore(@Param("before") LocalDateTime before);
}
