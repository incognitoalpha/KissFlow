package com.ibpa.notification.listener;

import com.ibpa.auth.entity.User;
import com.ibpa.auth.repository.UserRepository;
import com.ibpa.notification.entity.NotificationType;
import com.ibpa.notification.event.SlaBreachEvent;
import com.ibpa.notification.service.EmailService;
import com.ibpa.notification.service.NotificationService;
import com.ibpa.workflow.entity.WorkflowTask;
import com.ibpa.workflow.event.WorkflowAdvancedEvent;
import com.ibpa.workflow.repository.WorkflowTaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NotificationListener {

    private final EmailService emailService;
    private final NotificationService notificationService;
    private final UserRepository userRepository;
    private final WorkflowTaskRepository taskRepository;

    @EventListener
    public void handleSlaBreachEvent(SlaBreachEvent event) {
        if (event.getUserId() == null) return;

        userRepository.findById(event.getUserId()).ifPresent(user -> {
            taskRepository.findById(event.getTaskId()).ifPresent(task -> {
                String title = "SLA Breach Alert";
                String message = String.format(
                        "Task '%s' has breached its SLA deadline. Please take action.",
                        task.getNodeLabel()
                );

                notificationService.createNotification(
                    user,
                    NotificationType.SLA_BREACH,
                    title,
                    message,
                    "TASK",
                    task.getId()
                );

                emailService.sendEmail(user.getEmail(), title, message);
            });
        });
    }

    @EventListener
    public void handleWorkflowAdvancedEvent(WorkflowAdvancedEvent event) {
        taskRepository.findAll().stream()
                .filter(t -> t.getInstance().getId().equals(event.getInstanceId()))
                .filter(t -> t.getNodeId().equals(event.getToNodeId()))
                .filter(t -> t.getAssignedTo() != null)
                .forEach(task -> {
                    User user = task.getAssignedTo();
                    String title = "New Task Assigned";
                    String message = String.format(
                            "A new task has been assigned to you: %s",
                            task.getNodeLabel()
                    );

                    NotificationType type = "approval".equalsIgnoreCase(task.getNodeType())
                            ? NotificationType.APPROVAL_REQUIRED
                            : NotificationType.TASK_ASSIGNED;

                    notificationService.createNotification(
                        user,
                        type,
                        title,
                        message,
                        "TASK",
                        task.getId()
                    );

                    emailService.sendEmail(user.getEmail(), title, message);
                });
    }
}
