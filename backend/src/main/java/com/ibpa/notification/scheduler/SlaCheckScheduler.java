package com.ibpa.notification.scheduler;

import com.ibpa.notification.event.SlaBreachEvent;
import com.ibpa.workflow.entity.WorkflowTask;
import com.ibpa.workflow.repository.WorkflowTaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static com.ibpa.common.config.RabbitMQConfig.*;

@Component
@RequiredArgsConstructor
public class SlaCheckScheduler {

    private final WorkflowTaskRepository taskRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final RabbitTemplate rabbitTemplate;

    @Scheduled(fixedRate = 60_000)
    @Transactional
    public void checkOverdueTasks() {
        List<WorkflowTask> overdue = taskRepository.findPendingPastDeadline(Instant.now());

        for (WorkflowTask task : overdue) {
            if (!task.getSlaBreached()) {
                task.setSlaBreached(true);
                taskRepository.save(task);

                UUID userId = task.getAssignedTo() != null ? task.getAssignedTo().getId() : null;
                eventPublisher.publishEvent(new SlaBreachEvent(this, task.getId(), task.getInstance().getId(), userId));

                rabbitTemplate.convertAndSend(SLA_BREACH_EXCHANGE, SLA_BREACH_ROUTING_KEY,
                        new SlaBreachMessage(task.getId(), task.getInstance().getId(), userId));
            }
        }
    }

    public record SlaBreachMessage(UUID taskId, UUID instanceId, UUID userId) {}
}
