package com.ibpa.kissflow.client;

import com.ibpa.kissflow.config.KissflowProperties;
import com.ibpa.kissflow.dto.KissflowWorkflowRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class KissflowClientTest {

    @Mock
    private KissflowProperties properties;

    private KissflowClient kissflowClient;

    @BeforeEach
    void setUp() {
        kissflowClient = new KissflowClient(properties);
    }

    @Test
    void exportWorkflow_whenDisabled_throwsException() {
        when(properties.isEnabled()).thenReturn(false);

        KissflowWorkflowRequest request = KissflowWorkflowRequest.builder()
                .name("Test")
                .nodes(List.of())
                .edges(List.of())
                .build();

        assertThrows(IllegalStateException.class, () -> kissflowClient.exportWorkflow(request));
    }

    @Test
    void exportWorkflow_whenNoApiKey_throwsException() {
        when(properties.isEnabled()).thenReturn(true);
        when(properties.getApiKey()).thenReturn(null);

        KissflowWorkflowRequest request = KissflowWorkflowRequest.builder()
                .name("Test")
                .nodes(List.of())
                .edges(List.of())
                .build();

        assertThrows(IllegalStateException.class, () -> kissflowClient.exportWorkflow(request));
    }

    @Test
    void exportWorkflow_whenEmptyApiKey_throwsException() {
        when(properties.isEnabled()).thenReturn(true);
        when(properties.getApiKey()).thenReturn("  ");

        KissflowWorkflowRequest request = KissflowWorkflowRequest.builder()
                .name("Test")
                .nodes(List.of())
                .edges(List.of())
                .build();

        assertThrows(IllegalStateException.class, () -> kissflowClient.exportWorkflow(request));
    }
}
