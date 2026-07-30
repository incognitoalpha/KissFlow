package com.ibpa.notification.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.util.UUID;

@Getter
public class SlaBreachEvent extends ApplicationEvent {
    private final UUID taskId;
    private final UUID instanceId;
    private final UUID userId;

    public SlaBreachEvent(Object source, UUID taskId, UUID instanceId, UUID userId) {
        super(source);
        this.taskId = taskId;
        this.instanceId = instanceId;
        this.userId = userId;
    }
}
