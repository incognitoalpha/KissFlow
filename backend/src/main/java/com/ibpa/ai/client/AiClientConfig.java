package com.ibpa.ai.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Locale;

@Configuration
public class AiClientConfig {

    @Bean
    public AiClient aiClient(
            @Value("${ibpa.ai.provider:openai}") String provider,
            RestTemplateBuilder restTemplateBuilder,
            ObjectMapper objectMapper,
            @Value("${ibpa.ai.openai.api-key:}") String openaiApiKey,
            @Value("${ibpa.ai.openai.model:gpt-4-turbo-preview}") String openaiModel,
            @Value("${ibpa.ai.openai.api-url:https://api.openai.com/v1/chat/completions}") String openaiApiUrl,
            @Value("${ibpa.ai.gemini.api-key:}") String geminiApiKey,
            @Value("${ibpa.ai.gemini.model:gemini-2.5-flash}") String geminiModel,
            @Value("${ibpa.ai.gemini.api-url:https://generativelanguage.googleapis.com/v1beta/models/{model}:generateContent}") String geminiApiUrl,
            @Value("${ibpa.ai.grok.api-key:}") String grokApiKey,
            @Value("${ibpa.ai.grok.model:grok-3-mini}") String grokModel,
            @Value("${ibpa.ai.grok.api-url:https://api.x.ai/v1/chat/completions}") String grokApiUrl) {
        String normalized = provider == null ? "openai" : provider.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "openai" -> new OpenAIClient(restTemplateBuilder, objectMapper, openaiApiKey, openaiModel, openaiApiUrl);
            case "gemini" -> new GeminiClient(restTemplateBuilder, objectMapper, geminiApiKey, geminiModel, geminiApiUrl);
            case "grok" -> new GrokClient(restTemplateBuilder, objectMapper, grokApiKey, grokModel, grokApiUrl);
            default -> throw new IllegalStateException(
                    "Unsupported AI provider '" + provider + "'. Use openai, gemini, or grok.");
        };
    }
}
