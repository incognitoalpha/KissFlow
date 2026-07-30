package com.ibpa.workflow.model;

import lombok.Data;

@Data
public class WorkflowEdge {
    private String source;
    private String target;
    private String condition;
}
