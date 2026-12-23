package com.ibpa.workflow.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.util.UUID;

@Getter
public class WorkflowAdvancedEvent extends ApplicationEvent {
    private final UUID instanceId;
    private final String fromNodeId;
    private final String toNodeId;
    private final String action;
    private final String comment;
    private final UUID actorId;

    public WorkflowAdvancedEvent(Object source, UUID instanceId, String fromNodeId, String toNodeId, String action, String comment) {
        this(source, instanceId, fromNodeId, toNodeId, action, comment, null);
    }

    public WorkflowAdvancedEvent(
            Object source,
            UUID instanceId,
            String fromNodeId,
            String toNodeId,
            String action,
            String comment,
            UUID actorId) {
        super(source);
        this.instanceId = instanceId;
        this.fromNodeId = fromNodeId;
        this.toNodeId = toNodeId;
        this.action = action;
        this.comment = comment;
        this.actorId = actorId;
    }
}
