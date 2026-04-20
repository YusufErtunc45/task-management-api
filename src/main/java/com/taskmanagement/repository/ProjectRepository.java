package com.taskmanagement.repository;

import com.taskmanagement.entity.Project;
import com.taskmanagement.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {

    List<Project> findByOwnerId(Long ownerId);

    List<Project> findByIsActiveTrueAndOwnerId(Long ownerId);

    List<Project> findByNameContainingIgnoreCase(String name);

    List<Project> findByMembersContains(User user);

    Optional<Project> findByIdAndOwnerId(Long projectId, Long ownerId);

    @Query("""
            SELECT DISTINCT p FROM Project p LEFT JOIN p.members m
            WHERE (p.owner.id = :uid OR m.id = :uid)
            AND (:active IS NULL OR p.isActive = :active)
            """)
    Page<Project> findAccessibleForUser(
            @Param("uid") Long userId,
            @Param("active") Boolean isActive,
            Pageable pageable);

    @Modifying(clearAutomatically = true)
    @Query(value = "UPDATE projects SET deleted = true, deleted_at = CURRENT_TIMESTAMP WHERE id = :id AND deleted = false",
            nativeQuery = true)
    int softDeleteById(@Param("id") Long id);

    @Modifying(clearAutomatically = true)
    @Query(value = "UPDATE projects SET deleted = false, deleted_at = NULL WHERE id = :id AND deleted = true",
            nativeQuery = true)
    int restoreSoftDeletedById(@Param("id") Long id);
}
