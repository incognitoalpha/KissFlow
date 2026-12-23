package com.ibpa.workflow.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ibpa.auth.entity.User;
import com.ibpa.auth.repository.UserRepository;
import com.ibpa.common.exception.NotFoundException;
import com.ibpa.workflow.entity.WorkflowDefinition;
import com.ibpa.workflow.entity.WorkflowInstance;
import com.ibpa.workflow.entity.WorkflowTask;
import com.ibpa.workflow.event.WorkflowAdvancedEvent;
import com.ibpa.workflow.model.WorkflowEdge;
import com.ibpa.workflow.model.WorkflowGraph;
import com.ibpa.workflow.model.WorkflowNode;
import com.ibpa.workflow.repository.WorkflowDefinitionRepository;
import com.ibpa.workflow.repository.WorkflowInstanceRepository;
import com.ibpa.workflow.repository.WorkflowTaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WorkflowEngineService {

    private final WorkflowDefinitionRepository definitionRepository;
    private final WorkflowInstanceRepository instanceRepository;
    private final WorkflowTaskRepository taskRepository;
    private final UserRepository userRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final ObjectMapper objectMapper;

    @Transactional(readOnly = true)
    public List<WorkflowDefinition> listDefinitions() {
        return definitionRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public WorkflowDefinition createDefinition(String name, String description, String graphJson, UUID createdById) {
        User creator = userRepository.findById(createdById)
                .orElseThrow(() -> new NotFoundException("User not found"));

        WorkflowDefinition definition = new WorkflowDefinition();
        definition.setName(name);
        definition.setDescription(description);
        definition.setGraphJson(graphJson);
        definition.setCreatedBy(creator);
        return definitionRepository.save(definition);
    }

    @Transactional
    public WorkflowDefinition publishDefinition(UUID id) {
        WorkflowDefinition definition = definitionRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Workflow definition not found"));
        definition.setIsPublished(true);
        definition.setPublishedAt(Instant.now());
        return definitionRepository.save(definition);
    }

    @Transactional
    public WorkflowInstance startInstance(UUID definitionId, UUID startedById) {
        WorkflowDefinition definition = definitionRepository.findById(definitionId)
                .orElseThrow(() -> new NotFoundException("Workflow definition not found"));
        User starter = userRepository.findById(startedById)
                .orElseThrow(() -> new NotFoundException("User not found"));

        WorkflowGraph graph = parseGraph(definition.getGraphJson());
        String startNodeId = graph.getNodes().stream()
                .filter(n -> "start".equals(n.getType()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No start node found"))
                .getId();

        WorkflowInstance instance = new WorkflowInstance();
        instance.setDefinition(definition);
        instance.setStartedBy(starter);
        instance.setCurrentNodeId(startNodeId);
        return instanceRepository.save(instance);
    }

    @Transactional(readOnly = true)
    public List<WorkflowTask> getTasksForUser(UUID userId) {
        return taskRepository.findByAssignedToId(userId);
    }

    @Transactional(readOnly = true)
    public WorkflowInstance getInstance(UUID instanceId) {
        return instanceRepository.findById(instanceId)
                .orElseThrow(() -> new NotFoundException("Workflow instance not found"));
    }

    @Transactional
    public WorkflowInstance advance(UUID instanceId, String action, String comment) {
        return advance(instanceId, action, comment, null);
    }

    @Transactional
    public WorkflowInstance advance(UUID instanceId, String action, String comment, UUID actorId) {
        WorkflowInstance instance = instanceRepository.findByIdForUpdate(instanceId)
                .orElseThrow(() -> new NotFoundException("Workflow instance not found"));

        if (instance.getStatus() != WorkflowInstance.Status.RUNNING) {
            throw new IllegalStateException("Workflow instance is not running");
        }

        WorkflowGraph graph = parseGraph(instance.getDefinition().getGraphJson());
        WorkflowNode currentNode = findNode(graph, instance.getCurrentNodeId());
        WorkflowNode nextNode = resolveNext(graph, currentNode, action);

        String fromNodeId = instance.getCurrentNodeId();
        resolvePendingTasks(instance, fromNodeId, action, comment);
        instance.setCurrentNodeId(nextNode.getId());

        if ("end".equals(nextNode.getType())) {
            instance.setStatus(WorkflowInstance.Status.COMPLETED);
            instance.setCompletedAt(Instant.now());
        } else if ("task".equals(nextNode.getType()) || "approval".equals(nextNode.getType())) {
            createTask(instance, nextNode, nextNode.getSlaMinutes());
        }

        instanceRepository.save(instance);
        eventPublisher.publishEvent(new WorkflowAdvancedEvent(
                this, instanceId, fromNodeId, nextNode.getId(), action, comment, actorId));

        return instance;
    }

    private void resolvePendingTasks(WorkflowInstance instance, String nodeId, String action, String comment) {
        List<WorkflowTask> pending = taskRepository.findByInstanceIdAndStatus(instance.getId(), WorkflowTask.Status.PENDING);
        WorkflowTask.Status resolvedStatus = resolveTaskStatus(action);
        for (WorkflowTask task : pending) {
            if (!nodeId.equals(task.getNodeId())) continue;
            task.setStatus(resolvedStatus);
            task.setResolvedAt(Instant.now());
            task.setComment(comment);
            taskRepository.save(task);
        }
    }

    private WorkflowTask.Status resolveTaskStatus(String action) {
        String normalized = action == null ? "" : action.trim().toLowerCase();
        return switch (normalized) {
            case "approve", "approved" -> WorkflowTask.Status.APPROVED;
            case "reject", "rejected" -> WorkflowTask.Status.REJECTED;
            default -> WorkflowTask.Status.COMPLETED;
        };
    }

    private void createTask(WorkflowInstance instance, WorkflowNode node, Integer slaMinutes) {
        WorkflowTask task = new WorkflowTask();
        task.setInstance(instance);
        task.setNodeId(node.getId());
        task.setNodeType(node.getType());
        task.setNodeLabel(node.getLabel());

        if (node.getAssigneeRole() != null && !node.getAssigneeRole().isBlank()) {
            try {
                User.Role role = User.Role.valueOf(node.getAssigneeRole().trim().toUpperCase());
                userRepository.findFirstByRoleAndIsActiveTrue(role).ifPresent(task::setAssignedTo);
            } catch (IllegalArgumentException ignored) {
                // Unknown role in graph: leave task unassigned rather than failing execution.
            }
        }

        if (slaMinutes != null && slaMinutes > 0) {
            task.setSlaDeadline(Instant.now().plusSeconds(slaMinutes * 60L));
        }

        taskRepository.save(task);
    }

    private WorkflowGraph parseGraph(String graphJson) {
        try {
            return objectMapper.readValue(graphJson, WorkflowGraph.class);
        } catch (Exception e) {
            throw new IllegalStateException("Invalid workflow graph JSON", e);
        }
    }

    private WorkflowNode findNode(WorkflowGraph graph, String nodeId) {
        return graph.getNodes().stream()
                .filter(n -> n.getId().equals(nodeId))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Node not found: " + nodeId));
    }

    private WorkflowNode resolveNext(WorkflowGraph graph, WorkflowNode current, String action) {
        WorkflowEdge edge = graph.getEdges().stream()
                .filter(e -> e.getSource().equals(current.getId()))
                .filter(e -> matchesCondition(e.getCondition(), action))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No matching edge from node " + current.getId()));

        return findNode(graph, edge.getTarget());
    }

    private boolean matchesCondition(String condition, String action) {
        if (condition == null || condition.isBlank()) {
            return true;
        }
        if (action == null) {
            return false;
        }
        String normalizedCondition = condition.trim().toLowerCase();
        String normalizedAction = action.trim().toLowerCase();
        if (normalizedCondition.equals(normalizedAction)) {
            return true;
        }
        return switch (normalizedAction) {
            case "approve", "approved" -> normalizedCondition.equals("approved");
            case "reject", "rejected" -> normalizedCondition.equals("rejected");
            default -> false;
        };
    }
}
