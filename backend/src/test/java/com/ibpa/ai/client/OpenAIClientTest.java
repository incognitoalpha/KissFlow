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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class OpenAIClientTest {

    private static final String API_URL = "https://api.openai.test/v1/chat/completions";

    @Test
    void completePlainText_returnsAssistantContent() {
        AtomicReference<RestTemplate> restTemplate = new AtomicReference<>();
        OpenAIClient client = new OpenAIClient(
                new RestTemplateBuilder().additionalCustomizers(restTemplate::set),
                new ObjectMapper(),
                "test-key",
                "gpt-test",
                API_URL
        );
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate.get()).build();
        server.expect(requestTo(API_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer test-key"))
                .andExpect(content().json("""
                        {"model":"gpt-test","messages":[
                          {"role":"system","content":"System"},
                          {"role":"user","content":"Hello"}
                        ]}
                        """, true))
                .andRespond(withSuccess(
                        "{\"choices\":[{\"message\":{\"content\":\"World\"}}]}",
                        MediaType.APPLICATION_JSON));

        String result = client.completePlainText("System", "Hello");

        assertEquals("World", result);
        server.verify();
    }

    @Test
    void complete_jsonModeRequestsJsonResponseFormat() {
        AtomicReference<RestTemplate> restTemplate = new AtomicReference<>();
        OpenAIClient client = new OpenAIClient(
                new RestTemplateBuilder().additionalCustomizers(restTemplate::set),
                new ObjectMapper(),
                "test-key",
                "gpt-test",
                API_URL
        );
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate.get()).build();
        server.expect(requestTo(API_URL))
                .andExpect(content().json("""
                        {"response_format":{"type":"json_object"}}
                        """, false))
                .andRespond(withSuccess(
                        "{\"choices\":[{\"message\":{\"content\":\"{}\"}}]}",
                        MediaType.APPLICATION_JSON));

        String result = client.complete("System", "Generate");

        assertEquals("{}", result);
        server.verify();
    }

    @Test
    void complete_withoutApiKey_throwsExternalServiceException() {
        OpenAIClient client = new OpenAIClient(
                new RestTemplateBuilder(),
                new ObjectMapper(),
                "",
                "gpt-test",
                API_URL
        );

        assertThrows(ExternalServiceException.class, () -> client.completePlainText("System", "Hello"));
    }

    @Test
    void complete_whenProviderFails_throwsExternalServiceException() {
        AtomicReference<RestTemplate> restTemplate = new AtomicReference<>();
        OpenAIClient client = new OpenAIClient(
                new RestTemplateBuilder().additionalCustomizers(restTemplate::set),
                new ObjectMapper(),
                "test-key",
                "gpt-test",
                API_URL
        );
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate.get()).build();
        server.expect(requestTo(API_URL)).andRespond(withServerError());

        ExternalServiceException error = assertThrows(
                ExternalServiceException.class,
                () -> client.completePlainText("System", "Hello"));

        assertTrue(error.getMessage().contains("failed"));
        server.verify();
    }
}
