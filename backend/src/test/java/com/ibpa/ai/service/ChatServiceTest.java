package com.ibpa.ai.service;

import com.ibpa.ai.client.OpenAIClient;
import com.ibpa.workflow.entity.WorkflowInstance;
import com.ibpa.workflow.entity.WorkflowTask;
import com.ibpa.workflow.repository.WorkflowInstanceRepository;
import com.ibpa.workflow.repository.WorkflowTaskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private OpenAIClient openAIClient;

    @Mock
    private WorkflowInstanceRepository instanceRepo;

    @Mock
    private WorkflowTaskRepository taskRepo;

    private ChatService chatService;

    @BeforeEach
    void setUp() {
        chatService = new ChatService(openAIClient, instanceRepo, taskRepo);
    }

    @Test
    void chat_withWorkflowData_buildsContextAndCallsAI() {
        WorkflowInstance instance = new WorkflowInstance();
        instance.setId(UUID.randomUUID());
        instance.setStatus(WorkflowInstance.Status.RUNNING);
        instance.setCurrentNodeId("task-1");

        when(instanceRepo.findTop10ByOrderByStartedAtDesc()).thenReturn(List.of(instance));
        when(taskRepo.findPendingPastDeadline(any(Instant.class))).thenReturn(Collections.emptyList());
        when(openAIClient.completePlainText(anyString(), anyString())).thenReturn("AI response");

        String result = chatService.chat("What workflows are running?");

        assertEquals("AI response", result);

        ArgumentCaptor<String> systemPromptCaptor = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> userQuestionCaptor = ArgumentCaptor.forClass(String.class);

        verify(openAIClient).completePlainText(systemPromptCaptor.capture(), userQuestionCaptor.capture());

        String systemPrompt = systemPromptCaptor.getValue();
        assertTrue(systemPrompt.contains("workflow assistant"));
        assertTrue(systemPrompt.contains(instance.getId().toString()));
        assertTrue(systemPrompt.contains("RUNNING"));
        assertTrue(systemPrompt.contains("task-1"));

        assertEquals("What workflows are running?", userQuestionCaptor.getValue());
    }

    @Test
    void chat_withOverdueTasks_includesInContext() {
        UUID instanceId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();

        WorkflowInstance instance = new WorkflowInstance();
        instance.setId(instanceId);

        WorkflowTask overdueTask = new WorkflowTask();
        overdueTask.setId(taskId);
        overdueTask.setInstance(instance);
        overdueTask.setSlaBreached(true);

        when(instanceRepo.findTop10ByOrderByStartedAtDesc()).thenReturn(Collections.emptyList());
        when(taskRepo.findPendingPastDeadline(any(Instant.class))).thenReturn(List.of(overdueTask));
        when(openAIClient.completePlainText(anyString(), anyString())).thenReturn("There is 1 overdue task");

        String result = chatService.chat("Are there any overdue tasks?");

        assertEquals("There is 1 overdue task", result);

        ArgumentCaptor<String> systemPromptCaptor = ArgumentCaptor.forClass(String.class);
        verify(openAIClient).completePlainText(systemPromptCaptor.capture(), anyString());

        String systemPrompt = systemPromptCaptor.getValue();
        assertTrue(systemPrompt.contains("Overdue tasks"));
        assertTrue(systemPrompt.contains(taskId.toString()));
        assertTrue(systemPrompt.contains(instanceId.toString()));
    }

    @Test
    void chat_withNoData_buildsEmptyContext() {
        when(instanceRepo.findTop10ByOrderByStartedAtDesc()).thenReturn(Collections.emptyList());
        when(taskRepo.findPendingPastDeadline(any(Instant.class))).thenReturn(Collections.emptyList());
        when(openAIClient.completePlainText(anyString(), anyString())).thenReturn("No workflows are currently running");

        String result = chatService.chat("What is the status?");

        assertEquals("No workflows are currently running", result);

        ArgumentCaptor<String> systemPromptCaptor = ArgumentCaptor.forClass(String.class);
        verify(openAIClient).completePlainText(systemPromptCaptor.capture(), anyString());

        String systemPrompt = systemPromptCaptor.getValue();
        assertTrue(systemPrompt.contains("Recent workflow instances"));
        assertTrue(systemPrompt.contains("Overdue tasks"));
    }

    @Test
    void chat_withMultipleInstances_includesAllInContext() {
        WorkflowInstance instance1 = new WorkflowInstance();
        instance1.setId(UUID.randomUUID());
        instance1.setStatus(WorkflowInstance.Status.RUNNING);
        instance1.setCurrentNodeId("node-1");

        WorkflowInstance instance2 = new WorkflowInstance();
        instance2.setId(UUID.randomUUID());
        instance2.setStatus(WorkflowInstance.Status.COMPLETED);
        instance2.setCurrentNodeId("end");

        when(instanceRepo.findTop10ByOrderByStartedAtDesc()).thenReturn(List.of(instance1, instance2));
        when(taskRepo.findPendingPastDeadline(any(Instant.class))).thenReturn(Collections.emptyList());
        when(openAIClient.completePlainText(anyString(), anyString())).thenReturn("Two workflows found");

        String result = chatService.chat("Show me workflows");

        assertEquals("Two workflows found", result);

        ArgumentCaptor<String> systemPromptCaptor = ArgumentCaptor.forClass(String.class);
        verify(openAIClient).completePlainText(systemPromptCaptor.capture(), anyString());

        String systemPrompt = systemPromptCaptor.getValue();
        assertTrue(systemPrompt.contains(instance1.getId().toString()));
        assertTrue(systemPrompt.contains(instance2.getId().toString()));
        assertTrue(systemPrompt.contains("RUNNING"));
        assertTrue(systemPrompt.contains("COMPLETED"));
    }

    @Test
    void chat_passesUserQuestionUnmodified() {
        String userQuestion = "Why is instance #42 late?";

        when(instanceRepo.findTop10ByOrderByStartedAtDesc()).thenReturn(Collections.emptyList());
        when(taskRepo.findPendingPastDeadline(any(Instant.class))).thenReturn(Collections.emptyList());
        when(openAIClient.completePlainText(anyString(), eq(userQuestion))).thenReturn("Response");

        chatService.chat(userQuestion);

        verify(openAIClient).completePlainText(anyString(), eq(userQuestion));
    }
}
