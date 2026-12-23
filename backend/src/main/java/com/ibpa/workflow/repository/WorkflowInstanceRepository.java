package com.ibpa.workflow.repository;

import com.ibpa.workflow.entity.WorkflowInstance;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WorkflowInstanceRepository extends JpaRepository<WorkflowInstance, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM WorkflowInstance i WHERE i.id = :id")
    Optional<WorkflowInstance> findByIdForUpdate(UUID id);

    List<WorkflowInstance> findTop10ByOrderByStartedAtDesc();

    List<WorkflowInstance> findByDefinitionId(UUID definitionId);
}
