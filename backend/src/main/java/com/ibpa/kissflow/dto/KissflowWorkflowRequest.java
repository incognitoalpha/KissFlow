package com.ibpa.kissflow.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KissflowWorkflowRequest {
    private String name;
    private String description;
    private List<KissflowNode> nodes;
    private List<KissflowEdge> edges;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class KissflowNode {
        private String id;
        private String type;
        private String label;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class KissflowEdge {
        private String source;
        private String target;
    }
}
