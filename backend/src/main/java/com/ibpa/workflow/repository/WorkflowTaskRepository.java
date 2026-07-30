package com.ibpa.workflow.repository;

import com.ibpa.workflow.entity.WorkflowTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface WorkflowTaskRepository extends JpaRepository<WorkflowTask, UUID> {

    @Query("SELECT t FROM WorkflowTask t WHERE t.status = 'PENDING' AND t.slaDeadline < :now AND t.slaBreached = false")
    List<WorkflowTask> findPendingPastDeadline(Instant now);

    @Query("SELECT t FROM WorkflowTask t WHERE t.assignedTo.id = :userId ORDER BY t.createdAt DESC")
    List<WorkflowTask> findByAssignedToId(UUID userId);
}
