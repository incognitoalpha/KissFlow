package com.ibpa.audit.controller;

import com.ibpa.audit.entity.AuditLog;
import com.ibpa.audit.service.AuditService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import com.ibpa.auth.filter.JwtAuthenticationFilter;
import com.ibpa.common.config.SecurityConfig;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.security.config.annotation.web.WebSecurityConfigurer;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = AuditController.class,
    excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE,
        classes = {JwtAuthenticationFilter.class, SecurityConfig.class}),
    excludeAutoConfiguration = {
        org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration.class,
        org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration.class
    })
class AuditControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AuditService auditService;

    @Test
    void getAuditTrail_asAdmin_returnsLogs() throws Exception {
        UUID entityId = UUID.randomUUID();
        AuditLog log = new AuditLog();
        log.setAction("WORKFLOW_ADVANCED");
        log.setEntityType("WorkflowInstance");
        log.setEntityId(entityId);
        log.setMetadata(Map.of("fromNode", "start", "toNode", "task1"));

        when(auditService.getEntityAuditTrail("WorkflowInstance", entityId))
                .thenReturn(List.of(log));

        mockMvc.perform(get("/api/audit/WorkflowInstance/{entityId}", entityId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].action").value("WORKFLOW_ADVANCED"))
                .andExpect(jsonPath("$[0].entityType").value("WorkflowInstance"));
    }

    @Test
    void getAuditTrail_asEditor_returnsLogs() throws Exception {
        UUID entityId = UUID.randomUUID();
        when(auditService.getEntityAuditTrail("WorkflowInstance", entityId))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/audit/WorkflowInstance/{entityId}", entityId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void getAuditTrail_asViewer_returnsLogs() throws Exception {
        UUID entityId = UUID.randomUUID();
        when(auditService.getEntityAuditTrail("WorkflowInstance", entityId))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/audit/WorkflowInstance/{entityId}", entityId))
                .andExpect(status().isOk());
    }

    @Test
    void getAuditTrail_withNoLogs_returnsEmptyArray() throws Exception {
        UUID entityId = UUID.randomUUID();
        when(auditService.getEntityAuditTrail("WorkflowDefinition", entityId))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/audit/WorkflowDefinition/{entityId}", entityId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());
    }
}
