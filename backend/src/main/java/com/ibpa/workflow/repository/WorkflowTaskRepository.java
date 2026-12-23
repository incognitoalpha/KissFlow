package com.ibpa.workflow.repository;

import com.ibpa.workflow.entity.WorkflowTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface WorkflowTaskRepository extends JpaRepository<WorkflowTask, UUID> {

    @Query("SELECT t FROM WorkflowTask t JOIN FETCH t.instance LEFT JOIN FETCH t.assignedTo WHERE t.status = 'PENDING' AND t.slaDeadline < :now AND t.slaBreached = false")
    List<WorkflowTask> findPendingPastDeadline(Instant now);

    @Query("SELECT t FROM WorkflowTask t JOIN FETCH t.instance WHERE t.assignedTo.id = :userId ORDER BY t.createdAt DESC")
    List<WorkflowTask> findByAssignedToId(UUID userId);

    List<WorkflowTask> findByInstanceIdAndNodeId(UUID instanceId, String nodeId);

    List<WorkflowTask> findByInstanceIdAndStatus(UUID instanceId, WorkflowTask.Status status);

    long countByInstanceDefinitionIdAndSlaBreachedTrue(UUID definitionId);
}
