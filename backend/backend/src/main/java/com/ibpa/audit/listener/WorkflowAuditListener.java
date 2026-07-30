package com.ibpa.audit.listener;

import com.ibpa.audit.service.AuditService;
import com.ibpa.workflow.event.WorkflowAdvancedEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class WorkflowAuditListener {

    private final AuditService auditService;

    @Async
    @EventListener
    public void onWorkflowAdvanced(WorkflowAdvancedEvent event) {
        auditService.log(
            null, // ponytail: actor tracking added when auth context wired
            "WORKFLOW_ADVANCED",
            "WorkflowInstance",
            event.getInstanceId(),
            Map.of(
                "fromNode", event.getFromNodeId(),
                "toNode", event.getToNodeId(),
                "action", event.getAction(),
                "comment", event.getComment() != null ? event.getComment() : ""
            )
        );
    }
}
