package com.ibpa.notification.service;

import com.ibpa.notification.event.SlaBreachEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NotificationListener {

    private final EmailService emailService;

    @Async
    @EventListener
    public void handleSlaBreachEvent(SlaBreachEvent event) {
        if (event.getAssignedToId() != null) {
            emailService.sendSlaBreachNotification(
                event.getTaskId(),
                event.getInstanceId(),
                event.getAssignedToId()
            );
        }
    }
}
