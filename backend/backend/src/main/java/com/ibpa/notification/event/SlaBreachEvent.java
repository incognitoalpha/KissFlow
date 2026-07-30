package com.ibpa.notification.event;

import lombok.Getter;

import java.util.UUID;

@Getter
public class SlaBreachEvent {
    private final UUID taskId;
    private final UUID instanceId;
    private final UUID assignedToId;

    public SlaBreachEvent(UUID taskId, UUID instanceId, UUID assignedToId) {
        this.taskId = taskId;
        this.instanceId = instanceId;
        this.assignedToId = assignedToId;
    }
}
