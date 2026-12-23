package com.ibpa.kissflow.client;

import com.ibpa.kissflow.config.KissflowProperties;
import com.ibpa.kissflow.dto.KissflowWorkflowRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;

@Component
@RequiredArgsConstructor
@Slf4j
public class KissflowClient {

    private final KissflowProperties properties;
    private final RestTemplate restTemplate = new RestTemplateBuilder()
            .setConnectTimeout(Duration.ofSeconds(10))
            .setReadTimeout(Duration.ofSeconds(30))
            .build();

    public void exportWorkflow(KissflowWorkflowRequest request) {
        if (!properties.isEnabled()) {
            throw new IllegalStateException("Kissflow integration is not enabled");
        }

        if (properties.getApiKey() == null || properties.getApiKey().isBlank()) {
            throw new IllegalStateException("Kissflow API key is not configured");
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + properties.getApiKey());

        HttpEntity<KissflowWorkflowRequest> entity = new HttpEntity<>(request, headers);

        String url = properties.getApiUrl() + "/workflows";

        log.info("Exporting workflow to Kissflow: {}", request.getName());

        ResponseEntity<String> response = restTemplate.exchange(
                url,
                HttpMethod.POST,
                entity,
                String.class
        );

        if (!response.getStatusCode().is2xxSuccessful()) {
            throw new RuntimeException("Kissflow API returned error: " + response.getStatusCode());
        }

        log.info("Successfully exported workflow to Kissflow");
    }
}
