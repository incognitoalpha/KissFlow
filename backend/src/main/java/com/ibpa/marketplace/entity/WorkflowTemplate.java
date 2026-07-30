package com.ibpa.marketplace.entity;

import com.ibpa.common.entity.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "workflow_templates")
@Getter
@Setter
public class WorkflowTemplate extends BaseEntity {

    @Column(nullable = false)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(name = "category", length = 50)
    private String category; // HR, IT, Finance, General

    @Column(name = "graph_json", columnDefinition = "text", nullable = false)
    private String graphJson;

    @Column(name = "is_public", nullable = false)
    private Boolean isPublic = true;

    @Column(name = "clone_count", nullable = false)
    private Integer cloneCount = 0;
}
