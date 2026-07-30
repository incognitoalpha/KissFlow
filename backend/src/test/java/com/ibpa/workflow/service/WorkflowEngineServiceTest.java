package com.ibpa.workflow.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ibpa.auth.entity.User;
import com.ibpa.auth.repository.UserRepository;
import com.ibpa.workflow.entity.WorkflowDefinition;
import com.ibpa.workflow.entity.WorkflowInstance;
import com.ibpa.workflow.repository.WorkflowDefinitionRepository;
import com.ibpa.workflow.repository.WorkflowInstanceRepository;
import com.ibpa.workflow.repository.WorkflowTaskRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WorkflowEngineServiceTest {

    @Mock
    private WorkflowDefinitionRepository definitionRepository;

    @Mock
    private WorkflowInstanceRepository instanceRepository;

    @Mock
    private WorkflowTaskRepository taskRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private WorkflowEngineService service;

    @Test
    void createDefinition_withValidData_savesDefinition() {
        User user = new User();
        user.setId(UUID.randomUUID());

        when(userRepository.findById(any())).thenReturn(Optional.of(user));
        when(definitionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        WorkflowDefinition result = service.createDefinition("Test", "Desc", "{}", user.getId());

        assertNotNull(result);
        assertEquals("Test", result.getName());
        verify(definitionRepository).save(any(WorkflowDefinition.class));
    }

    @Test
    void publishDefinition_setsPublished() {
        WorkflowDefinition def = new WorkflowDefinition();
        def.setId(UUID.randomUUID());

        when(definitionRepository.findById(any())).thenReturn(Optional.of(def));
        when(definitionRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        WorkflowDefinition result = service.publishDefinition(def.getId());

        assertTrue(result.getIsPublished());
        assertNotNull(result.getPublishedAt());
    }
}
