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
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GrokClientTest {

    private static final String API_URL = "https://api.xai.test/v1/chat/completions";

    private static GrokClient client(AtomicReference<RestTemplate> restTemplate, String apiKey) {
        return new GrokClient(
                new RestTemplateBuilder().additionalCustomizers(restTemplate::set),
                new ObjectMapper(),
                apiKey,
                "grok-test",
                API_URL
        );
    }

    @Test
    void complete_usesBearerAuthAndJsonMode() {
        AtomicReference<RestTemplate> restTemplate = new AtomicReference<>();
        GrokClient client = client(restTemplate, "grok-key");
        MockRestServiceServer server = MockRestServiceServer.bindTo(restTemplate.get()).build();
        server.expect(requestTo(API_URL))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer grok-key"))
                .andExpect(content().json("""
                        {
                          "model": "grok-test",
                          "response_format": {"type": "json_object"},
                          "messages": [
                            {"role": "system", "content": "System"},
                            {"role": "user", "content": "Generate"}
                          ]
                        }
                        """, true))
                .andRespond(withSuccess(
                        "{\"choices\":[{\"message\":{\"content\":\"{}\"}}]}",
                        MediaType.APPLICATION_JSON));

        String result = client.complete("System", "Generate");

        assertEquals("{}", result);
        server.verify();
    }

    @Test
    void complete_withoutApiKey_throwsExternalServiceException() {
        GrokClient client = client(new AtomicReference<>(), "");

        assertThrows(ExternalServiceException.class,
                () -> client.completePlainText("System", "Hello"));
    }
}
