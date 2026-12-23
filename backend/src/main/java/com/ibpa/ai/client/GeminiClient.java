package com.ibpa.ai.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ibpa.common.exception.ExternalServiceException;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GeminiClient implements AiClient {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String model;
    private final String apiUrl;

    public GeminiClient(
            RestTemplateBuilder restTemplateBuilder,
            ObjectMapper objectMapper,
            String apiKey,
            String model,
            String apiUrl) {
        this.restTemplate = restTemplateBuilder
                .setConnectTimeout(Duration.ofSeconds(10))
                .setReadTimeout(Duration.ofSeconds(30))
                .build();
        this.objectMapper = objectMapper;
        this.apiKey = apiKey;
        this.model = model;
        this.apiUrl = apiUrl;
    }

    @Override
    public String complete(String systemPrompt, String userPrompt) {
        return complete(systemPrompt, userPrompt, true);
    }

    @Override
    public String completePlainText(String systemPrompt, String userPrompt) {
        return complete(systemPrompt, userPrompt, false);
    }

    private String complete(String systemPrompt, String userPrompt, boolean jsonMode) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new ExternalServiceException("AI provider is not configured");
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-goog-api-key", apiKey);

        Map<String, Object> request = new HashMap<>();
        request.put("system_instruction", Map.of(
                "parts", List.of(Map.of("text", systemPrompt))
        ));
        request.put("contents", List.of(Map.of(
                "role", "user",
                "parts", List.of(Map.of("text", userPrompt))
        )));
        if (jsonMode) {
            request.put("generationConfig", Map.of("responseMimeType", "application/json"));
        }

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(request, headers);
        String response;
        try {
            response = restTemplate.postForObject(apiUrl.replace("{model}", model), entity, String.class);
        } catch (RestClientException e) {
            throw new ExternalServiceException("AI provider request failed");
        }

        if (response == null || response.isBlank()) {
            throw new ExternalServiceException("AI provider returned an empty response");
        }

        try {
            JsonNode root = objectMapper.readTree(response);
            JsonNode parts = root.path("candidates").path(0).path("content").path("parts");
            if (!parts.isArray() || parts.isEmpty()) {
                throw new ExternalServiceException("AI provider returned an unexpected response");
            }
            StringBuilder content = new StringBuilder();
            for (JsonNode part : parts) {
                JsonNode text = part.path("text");
                if (text.isTextual()) {
                    content.append(text.asText());
                }
            }
            if (content.isEmpty()) {
                throw new ExternalServiceException("AI provider returned an unexpected response");
            }
            return content.toString();
        } catch (ExternalServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new ExternalServiceException("Invalid response from AI provider");
        }
    }
}
