package com.ibpa.ai.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.web.client.RestTemplateBuilder;

public class OpenAIClient extends OpenAiCompatibleClient {

    public OpenAIClient(
            RestTemplateBuilder restTemplateBuilder,
            ObjectMapper objectMapper,
            String apiKey,
            String model,
            String apiUrl) {
        super(restTemplateBuilder, objectMapper, apiKey, model, apiUrl);
    }
}
