package com.ibpa.workflow.model;

import lombok.Data;

import java.util.List;

@Data
public class WorkflowGraph {
    private List<WorkflowNode> nodes;
    private List<WorkflowEdge> edges;
}
