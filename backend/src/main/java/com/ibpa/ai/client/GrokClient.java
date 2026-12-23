package com.ibpa.ai.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.web.client.RestTemplateBuilder;

public class GrokClient extends OpenAiCompatibleClient {

    public GrokClient(
            RestTemplateBuilder restTemplateBuilder,
            ObjectMapper objectMapper,
            String apiKey,
            String model,
            String apiUrl) {
        super(restTemplateBuilder, objectMapper, apiKey, model, apiUrl);
    }
}
