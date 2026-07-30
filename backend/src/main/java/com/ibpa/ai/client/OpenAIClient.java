package com.ibpa.ai.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class OpenAIClient {

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper;

    @Value("${ibpa.ai.openai.api-key}")
    private String apiKey;

    @Value("${ibpa.ai.openai.model}")
    private String model;

    public String complete(String systemPrompt, String userPrompt) {
        return complete(systemPrompt, userPrompt, true);
    }

    public String completePlainText(String systemPrompt, String userPrompt) {
        return complete(systemPrompt, userPrompt, false);
    }

    private String complete(String systemPrompt, String userPrompt, boolean jsonMode) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);

        Map<String, Object> request = jsonMode
                ? Map.of(
                        "model", model,
                        "messages", List.of(
                                Map.of("role", "system", "content", systemPrompt),
                                Map.of("role", "user", "content", userPrompt)
                        ),
                        "response_format", Map.of("type", "json_object")
                )
                : Map.of(
                        "model", model,
                        "messages", List.of(
                                Map.of("role", "system", "content", systemPrompt),
                                Map.of("role", "user", "content", userPrompt)
                        )
                );

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);
        String response = restTemplate.postForObject(
                "https://api.openai.com/v1/chat/completions",
                entity,
                String.class
        );

        try {
            JsonNode root = objectMapper.readTree(response);
            return root.path("choices").get(0).path("message").path("content").asText();
        } catch (Exception e) {
            throw new RuntimeException("Failed to parse OpenAI response", e);
        }
    }
}
