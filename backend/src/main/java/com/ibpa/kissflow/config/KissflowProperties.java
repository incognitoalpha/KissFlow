package com.ibpa.kissflow.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "kissflow")
@Data
public class KissflowProperties {
    private String apiUrl = "https://api.kissflow.com/v1";
    private String apiKey;
    private boolean enabled = false;
}
