package com.ibpa.ai.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AiClientConfigTest {

    private final AiClientConfig config = new AiClientConfig();

    private AiClient create(String provider) {
        return config.aiClient(
                provider,
                new RestTemplateBuilder(),
                new ObjectMapper(),
                "openai-key", "gpt-test", "https://api.openai.test/v1/chat/completions",
                "gemini-key", "gemini-test", "https://gemini.test/{model}:generateContent",
                "grok-key", "grok-test", "https://api.xai.test/v1/chat/completions"
        );
    }

    @Test
    void selectsEachConfiguredProvider_caseInsensitively() {
        assertInstanceOf(OpenAIClient.class, create("openai"));
        assertInstanceOf(GeminiClient.class, create(" GEMINI "));
        assertInstanceOf(GrokClient.class, create("Grok"));
    }

    @Test
    void unsupportedProvider_failsFast() {
        assertThrows(IllegalStateException.class, () -> create("unknown"));
    }
}
