package com.ibpa.workflow.model;

import lombok.Data;

@Data
public class WorkflowNode {
    private String id;
    private String type;
    private String label;
    private String assigneeRole;
    private Integer slaMinutes; // ponytail: null = no SLA
}
