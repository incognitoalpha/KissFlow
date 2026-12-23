package com.ibpa.notification.listener;

import com.ibpa.auth.entity.User;
import com.ibpa.auth.repository.UserRepository;
import com.ibpa.notification.entity.NotificationType;
import com.ibpa.notification.event.SlaBreachEvent;
import com.ibpa.notification.service.EmailService;
import com.ibpa.notification.service.NotificationService;
import com.ibpa.workflow.entity.WorkflowInstance;
import com.ibpa.workflow.entity.WorkflowTask;
import com.ibpa.workflow.event.WorkflowAdvancedEvent;
import com.ibpa.workflow.repository.WorkflowTaskRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationListenerTest {

    @Mock
    private EmailService emailService;

    @Mock
    private NotificationService notificationService;

    @Mock
    private UserRepository userRepository;

    @Mock
    private WorkflowTaskRepository taskRepository;

    @InjectMocks
    private NotificationListener notificationListener;

    @Test
    void handleSlaBreachEvent_withValidUser_createsNotificationAndSendsEmail() {
        UUID userId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        UUID instanceId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);
        user.setEmail("user@example.com");

        WorkflowTask task = new WorkflowTask();
        task.setId(taskId);
        task.setNodeLabel("Approval Task");
        WorkflowInstance instance = new WorkflowInstance();
        instance.setId(instanceId);
        task.setInstance(instance);

        SlaBreachEvent event = new SlaBreachEvent(this, taskId, instanceId, userId);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(taskRepository.findById(taskId)).thenReturn(Optional.of(task));

        notificationListener.handleSlaBreachEvent(event);

        verify(notificationService).createNotification(
                eq(user),
                eq(NotificationType.SLA_BREACH),
                eq("SLA Breach Alert"),
                contains("Approval Task"),
                eq("TASK"),
                eq(taskId)
        );

        verify(emailService).sendEmail(
                eq("user@example.com"),
                eq("SLA Breach Alert"),
                contains("Approval Task")
        );
    }

    @Test
    void handleSlaBreachEvent_withNullUserId_doesNotSendEmail() {
        UUID taskId = UUID.randomUUID();
        UUID instanceId = UUID.randomUUID();

        SlaBreachEvent event = new SlaBreachEvent(this, taskId, instanceId, null);

        notificationListener.handleSlaBreachEvent(event);

        verify(userRepository, never()).findById(any());
        verify(emailService, never()).sendEmail(anyString(), anyString(), anyString());
    }

    @Test
    void handleSlaBreachEvent_withUserNotFound_doesNotSendEmail() {
        UUID userId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        UUID instanceId = UUID.randomUUID();

        SlaBreachEvent event = new SlaBreachEvent(this, taskId, instanceId, userId);

        when(userRepository.findById(userId)).thenReturn(Optional.empty());

        notificationListener.handleSlaBreachEvent(event);

        verify(emailService, never()).sendEmail(anyString(), anyString(), anyString());
    }

    @Test
    void handleSlaBreachEvent_withTaskNotFound_doesNotSendEmail() {
        UUID userId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        UUID instanceId = UUID.randomUUID();

        User user = new User();
        user.setId(userId);
        user.setEmail("user@example.com");

        SlaBreachEvent event = new SlaBreachEvent(this, taskId, instanceId, userId);

        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(taskRepository.findById(taskId)).thenReturn(Optional.empty());

        notificationListener.handleSlaBreachEvent(event);

        verify(emailService, never()).sendEmail(anyString(), anyString(), anyString());
    }

    @Test
    void handleWorkflowAdvancedEvent_withAssignedApprovalTask_createsNotificationAndSendsEmail() {
        UUID instanceId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        String toNodeId = "task-1";

        User user = new User();
        user.setEmail("assignee@example.com");

        WorkflowTask task = new WorkflowTask();
        task.setId(taskId);
        task.setNodeId(toNodeId);
        task.setNodeLabel("Review Document");
        task.setNodeType("approval");
        task.setAssignedTo(user);
        WorkflowInstance instance = new WorkflowInstance();
        instance.setId(instanceId);
        task.setInstance(instance);

        WorkflowAdvancedEvent event = new WorkflowAdvancedEvent(this, instanceId, "start", toNodeId, "approve", null);

        when(taskRepository.findByInstanceIdAndNodeId(instanceId, "task-1")).thenReturn(List.of(task));

        notificationListener.handleWorkflowAdvancedEvent(event);

        verify(notificationService).createNotification(
                eq(user),
                eq(NotificationType.APPROVAL_REQUIRED),
                eq("New Task Assigned"),
                contains("Review Document"),
                eq("TASK"),
                eq(taskId)
        );

        verify(emailService).sendEmail(
                eq("assignee@example.com"),
                eq("New Task Assigned"),
                contains("Review Document")
        );
    }

    @Test
    void handleWorkflowAdvancedEvent_withAssignedRegularTask_createsTaskAssignedNotification() {
        UUID instanceId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        String toNodeId = "task-1";

        User user = new User();
        user.setEmail("assignee@example.com");

        WorkflowTask task = new WorkflowTask();
        task.setId(taskId);
        task.setNodeId(toNodeId);
        task.setNodeLabel("Process Data");
        task.setNodeType("task");
        task.setAssignedTo(user);
        WorkflowInstance instance = new WorkflowInstance();
        instance.setId(instanceId);
        task.setInstance(instance);

        WorkflowAdvancedEvent event = new WorkflowAdvancedEvent(this, instanceId, "start", toNodeId, "next", null);

        when(taskRepository.findByInstanceIdAndNodeId(instanceId, "task-1")).thenReturn(List.of(task));

        notificationListener.handleWorkflowAdvancedEvent(event);

        verify(notificationService).createNotification(
                eq(user),
                eq(NotificationType.TASK_ASSIGNED),
                eq("New Task Assigned"),
                contains("Process Data"),
                eq("TASK"),
                eq(taskId)
        );
    }

    @Test
    void handleWorkflowAdvancedEvent_withUnassignedTask_doesNotSendEmail() {
        UUID instanceId = UUID.randomUUID();
        String toNodeId = "task-1";

        WorkflowTask task = new WorkflowTask();
        task.setNodeId(toNodeId);
        task.setNodeLabel("Automated Task");
        task.setAssignedTo(null);
        WorkflowInstance instance = new WorkflowInstance();
        instance.setId(instanceId);
        task.setInstance(instance);

        WorkflowAdvancedEvent event = new WorkflowAdvancedEvent(this, instanceId, "start", toNodeId, "next", null);

        when(taskRepository.findByInstanceIdAndNodeId(instanceId, "task-1")).thenReturn(List.of(task));

        notificationListener.handleWorkflowAdvancedEvent(event);

        verify(emailService, never()).sendEmail(anyString(), anyString(), anyString());
    }

    @Test
    void handleWorkflowAdvancedEvent_withDifferentInstance_doesNotSendEmail() {
        UUID instanceId = UUID.randomUUID();
        UUID differentInstanceId = UUID.randomUUID();

        User user = new User();
        user.setEmail("user@example.com");

        WorkflowTask task = new WorkflowTask();
        task.setNodeId("task-1");
        task.setAssignedTo(user);
        WorkflowInstance differentInstance = new WorkflowInstance();
        differentInstance.setId(differentInstanceId);
        task.setInstance(differentInstance);

        WorkflowAdvancedEvent event = new WorkflowAdvancedEvent(this, instanceId, "start", "task-1", "next", null);

        // Task belongs to a different instance, so the scoped query for this instance returns nothing.
        when(taskRepository.findByInstanceIdAndNodeId(instanceId, "task-1")).thenReturn(List.of());

        notificationListener.handleWorkflowAdvancedEvent(event);

        verify(emailService, never()).sendEmail(anyString(), anyString(), anyString());
    }

    @Test
    void handleWorkflowAdvancedEvent_withNoMatchingTasks_doesNotSendEmail() {
        UUID instanceId = UUID.randomUUID();

        WorkflowAdvancedEvent event = new WorkflowAdvancedEvent(this, instanceId, "start", "task-1", "next", null);

        when(taskRepository.findByInstanceIdAndNodeId(instanceId, "task-1")).thenReturn(List.of());

        notificationListener.handleWorkflowAdvancedEvent(event);

        verify(emailService, never()).sendEmail(anyString(), anyString(), anyString());
    }
}
