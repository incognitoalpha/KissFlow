package com.ibpa.notification.scheduler;

import com.ibpa.notification.event.SlaBreachEvent;
import com.ibpa.workflow.entity.WorkflowTask;
import com.ibpa.workflow.repository.WorkflowTaskRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class SlaCheckScheduler {

    private final WorkflowTaskRepository taskRepo;
    private final ApplicationEventPublisher events;

    @Scheduled(fixedRate = 60_000) // ponytail: every 60s, tune if breach detection lag matters
    public void checkOverdueTasks() {
        List<WorkflowTask> overdue = taskRepo.findPendingPastDeadline(Instant.now());
        for (WorkflowTask task : overdue) {
            task.markBreached();
            taskRepo.save(task);
            events.publishEvent(new SlaBreachEvent(
                task.getId(),
                task.getInstance().getId(),
                task.getAssignedTo() != null ? task.getAssignedTo().getId() : null
            ));
            log.info("SLA breach detected for task {} in instance {}", task.getId(), task.getInstance().getId());
        }
    }
}
