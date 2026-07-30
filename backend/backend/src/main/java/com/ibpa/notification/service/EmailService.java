package com.ibpa.notification.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@Slf4j
public class EmailService {

    public void sendSlaBreachNotification(UUID taskId, UUID instanceId, UUID userId) {
        // ponytail: log-only for now, wire SMTP when demos need it
        log.warn("SLA BREACH: Task {} in instance {} assigned to user {}", taskId, instanceId, userId);
    }
}
