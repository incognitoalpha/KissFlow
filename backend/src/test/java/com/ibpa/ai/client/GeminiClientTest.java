package com.ibpa.ai.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ibpa.common.exception.ExternalServiceException;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GeminiClientTest {

    private static final String API_URL =
            "https://generativelanguage.test/v1beta/models/{model}:generateContent";

    private static GeminiClient client(AtomicReference<RestTemplate> restTemplate, String apiKey) {
        return new GeminiClient(
                new RestTemplateBuilder().additionalCustomizers(restTemplate::set),
                new ObjectMapper(),
                apiKey,
                "gemini-test",
                API_URL
        );
    }

    @Test
    void completePlainText_postsPromptAndReturnsText() {
        AtomicReference<RestTemplate> restTemplate = new AtomicReference<>();
        GeminiClient client = client(restTemplate, "gemini-key");
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate.get()).build();
        server.expect(requestTo(
                        "https://generativelanguage.test/v1beta/models/gemini-test:generateContent"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("x-goog-api-key", "gemini-key"))
                .andExpect(content().json("""
                        {
                          "system_instruction": {"parts":[{"text":"System"}]},
                          "contents": [{"role":"user","parts":[{"text":"Hello"}]}]
                        }
                        """, true))
                .andRespond(withSuccess(
                        "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"Hello \"},{\"text\":\"World\"}]}}]}",
                        MediaType.APPLICATION_JSON));

        String result = client.completePlainText("System", "Hello");

        assertEquals("Hello World", result);
        server.verify();
    }

    @Test
    void complete_requestsJsonResponseMimeType() {
        AtomicReference<RestTemplate> restTemplate = new AtomicReference<>();
        GeminiClient client = client(restTemplate, "gemini-key");
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate.get()).build();
        server.expect(requestTo(
                        "https://generativelanguage.test/v1beta/models/gemini-test:generateContent"))
                .andExpect(content().json("""
                        {"generationConfig":{"responseMimeType":"application/json"}}
                        """, false))
                .andRespond(withSuccess(
                        "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"{}\"}]}}]}",
                        MediaType.APPLICATION_JSON));

        String result = client.complete("System", "Generate");

        assertEquals("{}", result);
        server.verify();
    }

    @Test
    void complete_withoutApiKey_throwsExternalServiceException() {
        GeminiClient client = client(new AtomicReference<>(), "");

        assertThrows(ExternalServiceException.class,
                () -> client.completePlainText("System", "Hello"));
    }

    @Test
    void complete_whenProviderFails_throwsExternalServiceException() {
        AtomicReference<RestTemplate> restTemplate = new AtomicReference<>();
        GeminiClient client = client(restTemplate, "gemini-key");
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate.get()).build();
        server.expect(requestTo(
                        "https://generativelanguage.test/v1beta/models/gemini-test:generateContent"))
                .andRespond(withServerError());

        assertThrows(ExternalServiceException.class,
                () -> client.completePlainText("System", "Hello"));
        server.verify();
    }
}
