package com.ibpa.ai.client;

public interface AiClient {

    String complete(String systemPrompt, String userPrompt);

    String completePlainText(String systemPrompt, String userPrompt);
}
