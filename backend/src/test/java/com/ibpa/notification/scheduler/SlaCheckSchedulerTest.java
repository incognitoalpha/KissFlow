package com.ibpa.notification.scheduler;

import com.ibpa.auth.entity.User;
import com.ibpa.notification.event.SlaBreachEvent;
import com.ibpa.workflow.entity.WorkflowInstance;
import com.ibpa.workflow.entity.WorkflowTask;
import com.ibpa.workflow.repository.WorkflowTaskRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SlaCheckSchedulerTest {

    @Mock
    private WorkflowTaskRepository taskRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private RabbitTemplate rabbitTemplate;

    @InjectMocks
    private SlaCheckScheduler slaCheckScheduler;

    @Test
    void checkOverdueTasks_withOverdueTasks_marksAsBreached() {
        WorkflowTask overdueTask = createOverdueTask();

        when(taskRepository.findPendingPastDeadline(any(Instant.class)))
                .thenReturn(List.of(overdueTask));
        when(taskRepository.save(any(WorkflowTask.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        slaCheckScheduler.checkOverdueTasks();

        assertTrue(overdueTask.getSlaBreached());
        verify(taskRepository).save(overdueTask);
        verify(eventPublisher).publishEvent(any(SlaBreachEvent.class));
        verify(rabbitTemplate).convertAndSend(anyString(), anyString(), any(Object.class));
    }

    @Test
    void checkOverdueTasks_withMultipleOverdueTasks_processesAll() {
        WorkflowTask task1 = createOverdueTask();
        WorkflowTask task2 = createOverdueTask();
        WorkflowTask task3 = createOverdueTask();

        when(taskRepository.findPendingPastDeadline(any(Instant.class)))
                .thenReturn(List.of(task1, task2, task3));
        when(taskRepository.save(any(WorkflowTask.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        slaCheckScheduler.checkOverdueTasks();

        verify(taskRepository, times(3)).save(any(WorkflowTask.class));
        verify(eventPublisher, times(3)).publishEvent(any(SlaBreachEvent.class));
        verify(rabbitTemplate, times(3)).convertAndSend(anyString(), anyString(), any(Object.class));
    }

    @Test
    void checkOverdueTasks_withAlreadyBreachedTask_doesNotProcessAgain() {
        WorkflowTask alreadyBreached = createOverdueTask();
        alreadyBreached.setSlaBreached(true);

        when(taskRepository.findPendingPastDeadline(any(Instant.class)))
                .thenReturn(List.of(alreadyBreached));

        slaCheckScheduler.checkOverdueTasks();

        verify(taskRepository, never()).save(any(WorkflowTask.class));
        verify(eventPublisher, never()).publishEvent(any(SlaBreachEvent.class));
        verify(rabbitTemplate, never()).convertAndSend(anyString(), anyString(), any(Object.class));
    }

    @Test
    void checkOverdueTasks_withNoOverdueTasks_doesNothing() {
        when(taskRepository.findPendingPastDeadline(any(Instant.class)))
                .thenReturn(List.of());

        slaCheckScheduler.checkOverdueTasks();

        verify(taskRepository, never()).save(any(WorkflowTask.class));
        verify(eventPublisher, never()).publishEvent(any(SlaBreachEvent.class));
        verify(rabbitTemplate, never()).convertAndSend(anyString(), anyString(), any(Object.class));
    }

    @Test
    void checkOverdueTasks_publishesCorrectEventData() {
        WorkflowTask overdueTask = createOverdueTask();
        UUID taskId = UUID.randomUUID();
        UUID instanceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        overdueTask.setId(taskId);
        WorkflowInstance instance = new WorkflowInstance();
        instance.setId(instanceId);
        overdueTask.setInstance(instance);

        User user = new User();
        user.setId(userId);
        overdueTask.setAssignedTo(user);

        when(taskRepository.findPendingPastDeadline(any(Instant.class)))
                .thenReturn(List.of(overdueTask));
        when(taskRepository.save(any(WorkflowTask.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        slaCheckScheduler.checkOverdueTasks();

        ArgumentCaptor<SlaBreachEvent> eventCaptor = ArgumentCaptor.forClass(SlaBreachEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());

        SlaBreachEvent event = eventCaptor.getValue();
        assertEquals(taskId, event.getTaskId());
        assertEquals(instanceId, event.getInstanceId());
        assertEquals(userId, event.getUserId());
    }

    @Test
    void checkOverdueTasks_sendsCorrectRabbitMessage() {
        WorkflowTask overdueTask = createOverdueTask();
        UUID taskId = UUID.randomUUID();
        UUID instanceId = UUID.randomUUID();
        UUID userId = UUID.randomUUID();

        overdueTask.setId(taskId);
        WorkflowInstance instance = new WorkflowInstance();
        instance.setId(instanceId);
        overdueTask.setInstance(instance);

        User user = new User();
        user.setId(userId);
        overdueTask.setAssignedTo(user);

        when(taskRepository.findPendingPastDeadline(any(Instant.class)))
                .thenReturn(List.of(overdueTask));
        when(taskRepository.save(any(WorkflowTask.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        slaCheckScheduler.checkOverdueTasks();

        ArgumentCaptor<SlaCheckScheduler.SlaBreachMessage> messageCaptor =
            ArgumentCaptor.forClass(SlaCheckScheduler.SlaBreachMessage.class);
        verify(rabbitTemplate).convertAndSend(anyString(), anyString(), messageCaptor.capture());

        SlaCheckScheduler.SlaBreachMessage message = messageCaptor.getValue();
        assertEquals(taskId, message.taskId());
        assertEquals(instanceId, message.instanceId());
        assertEquals(userId, message.userId());
    }

    @Test
    void checkOverdueTasks_withUnassignedTask_handlesNullUser() {
        WorkflowTask overdueTask = createOverdueTask();
        overdueTask.setAssignedTo(null);

        when(taskRepository.findPendingPastDeadline(any(Instant.class)))
                .thenReturn(List.of(overdueTask));
        when(taskRepository.save(any(WorkflowTask.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        assertDoesNotThrow(() -> slaCheckScheduler.checkOverdueTasks());

        ArgumentCaptor<SlaBreachEvent> eventCaptor = ArgumentCaptor.forClass(SlaBreachEvent.class);
        verify(eventPublisher).publishEvent(eventCaptor.capture());

        SlaBreachEvent event = eventCaptor.getValue();
        assertNull(event.getUserId());
    }

    private WorkflowTask createOverdueTask() {
        WorkflowTask task = new WorkflowTask();
        task.setId(UUID.randomUUID());
        task.setNodeId("task-1");
        task.setNodeType("task");
        task.setNodeLabel("Test Task");
        task.setStatus(WorkflowTask.Status.PENDING);
        task.setSlaDeadline(Instant.now().minus(1, ChronoUnit.HOURS));
        task.setSlaBreached(false);

        WorkflowInstance instance = new WorkflowInstance();
        instance.setId(UUID.randomUUID());
        task.setInstance(instance);

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("user@example.com");
        task.setAssignedTo(user);

        return task;
    }
}
