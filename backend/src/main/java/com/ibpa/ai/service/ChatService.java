package com.ibpa.ai.service;

import com.ibpa.ai.client.OpenAIClient;
import com.ibpa.workflow.entity.WorkflowInstance;
import com.ibpa.workflow.entity.WorkflowTask;
import com.ibpa.workflow.repository.WorkflowInstanceRepository;
import com.ibpa.workflow.repository.WorkflowTaskRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final OpenAIClient openAIClient;
    private final WorkflowInstanceRepository instanceRepo;
    private final WorkflowTaskRepository taskRepo;

    @Transactional(readOnly = true)
    public String chat(String userQuestion) {
        // ponytail: build context from live data, no RAG/embeddings
        String context = buildContext();

        String systemPrompt = """
                You are a workflow assistant. Answer questions about workflow execution state.
                Use the provided context data. Be concise.

                Context:
                %s
                """.formatted(context);

        return openAIClient.completePlainText(systemPrompt, userQuestion);
    }

    private String buildContext() {
        List<WorkflowInstance> recent = instanceRepo.findTop10ByOrderByStartedAtDesc();
        List<WorkflowTask> overdue = taskRepo.findPendingPastDeadline(Instant.now());

        StringBuilder ctx = new StringBuilder();
        ctx.append("Recent workflow instances:\n");
        recent.forEach(i -> ctx.append("- ID: %s, Status: %s, Node: %s\n"
                .formatted(i.getId(), i.getStatus(), i.getCurrentNodeId())));

        ctx.append("\nOverdue tasks:\n");
        overdue.forEach(t -> ctx.append("- Task %s (instance %s) breached SLA\n"
                .formatted(t.getId(), t.getInstance().getId())));

        return ctx.toString();
    }
}
