package com.ibpa.ai.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ibpa.common.exception.ExternalServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
public class OpenAIClient {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String model;
    private final String apiUrl;

    public OpenAIClient(
            RestTemplateBuilder restTemplateBuilder,
            ObjectMapper objectMapper,
            @Value("${ibpa.ai.openai.api-key}") String apiKey,
            @Value("${ibpa.ai.openai.model}") String model,
            @Value("${ibpa.ai.openai.api-url:https://api.openai.com/v1/chat/completions}") String apiUrl) {
        this.restTemplate = restTemplateBuilder
                .setConnectTimeout(Duration.ofSeconds(10))
                .setReadTimeout(Duration.ofSeconds(30))
                .build();
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.model = model;
        this.apiUrl = apiUrl;
    }

    public String complete(String systemPrompt, String userPrompt) {
        return complete(systemPrompt, userPrompt, true);
    }

    public String completePlainText(String systemPrompt, String userPrompt) {
        return complete(systemPrompt, userPrompt, false);
    }

    private String complete(String systemPrompt, String userPrompt, boolean jsonMode) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new ExternalServiceException("AI provider is not configured");
        }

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
        String response;
        try {
            response = restTemplate.postForObject(apiUrl, entity, String.class);
        } catch (RestClientException e) {
            throw new ExternalServiceException("AI provider request failed");
        }

        if (response == null || response.isBlank()) {
            throw new ExternalServiceException("AI provider returned an empty response");
        }

        try {
            JsonNode root = objectMapper.readTree(response);
            JsonNode content = root.path("choices").path(0).path("message").path("content");
            if (content.isMissingNode() || content.isNull()) {
                throw new ExternalServiceException("AI provider returned an unexpected response");
            }
            return content.asText();
        } catch (ExternalServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ExternalServiceException("Invalid response from AI provider");
        }
    }
}
