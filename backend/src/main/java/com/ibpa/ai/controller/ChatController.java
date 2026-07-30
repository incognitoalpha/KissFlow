package com.ibpa.ai.controller;

import com.ibpa.ai.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai/chat")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'EDITOR', 'VIEWER')")
    public String chat(@RequestBody ChatRequest request) {
        return chatService.chat(request.question());
    }

    public record ChatRequest(String question) {}
}
