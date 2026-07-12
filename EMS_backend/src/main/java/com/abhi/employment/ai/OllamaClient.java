package com.abhi.employment.ai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Low-level client for a local Ollama server (https://ollama.com).
 * Talks to the /api/chat endpoint over plain HTTP using Spring's RestClient.
 * No external Spring AI dependency is required, which keeps the build
 * decoupled from the Spring Boot version.
 */
@Component
public class OllamaClient {

    private final RestClient restClient;
    private final String model;
    private final ObjectMapper objectMapper;

    public OllamaClient(
            @Value("${ollama.base-url:http://localhost:11434}") String baseUrl,
            @Value("${ollama.model:llama3.1}") String model,
            @Value("${ollama.timeout-seconds:120}") int timeoutSeconds,
            ObjectMapper objectMapper) {
        this.model = model;
        this.objectMapper = objectMapper;

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        int millis = timeoutSeconds * 1000;
        factory.setConnectTimeout(millis);
        factory.setReadTimeout(millis);

        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    /**
     * Send a system + user prompt and return the assistant's text reply.
     *
     * @param jsonMode when true, asks Ollama to constrain output to valid JSON
     *                 and uses temperature 0 for deterministic structure.
     */
    public String chat(String systemPrompt, String userPrompt, boolean jsonMode) {
        Map<String, Object> body = new HashMap<>();
        body.put("model", model);
        body.put("stream", false);

        List<Map<String, String>> messages = new ArrayList<>();
        if (systemPrompt != null && !systemPrompt.isBlank()) {
            messages.add(Map.of("role", "system", "content", systemPrompt));
        }
        messages.add(Map.of("role", "user", "content", userPrompt));
        body.put("messages", messages);

        if (jsonMode) {
            body.put("format", "json");
        }
        body.put("options", Map.of("temperature", jsonMode ? 0.0 : 0.4));

        try {
            OllamaChatResponse response = restClient.post()
                    .uri("/api/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(OllamaChatResponse.class);

            if (response == null || response.message() == null
                    || response.message().content() == null) {
                throw new AiException("Ollama returned an empty response.");
            }
            return response.message().content().trim();
        } catch (ResourceAccessException e) {
            throw new AiException(
                    "Could not reach the Ollama server. Make sure 'ollama serve' is running "
                            + "and the model has been pulled (e.g. 'ollama pull " + model + "').", e);
        } catch (RestClientException e) {
            throw new AiException("Ollama request failed: " + e.getMessage(), e);
        }
    }

    /**
     * Convenience method: ask the model to return JSON and parse it into the
     * given type. Uses jsonMode so the response is guaranteed to be valid JSON.
     */
    public <T> T chatForObject(String systemPrompt, String userPrompt, Class<T> type) {
        String content = chat(systemPrompt, userPrompt, true);
        try {
            return objectMapper.readValue(content, type);
        } catch (Exception e) {
            throw new AiException("Failed to parse AI response as "
                    + type.getSimpleName() + ". Raw response: " + content, e);
        }
    }

    // --- Minimal mappings of the Ollama /api/chat response ---

    @JsonIgnoreProperties(ignoreUnknown = true)
    record OllamaChatResponse(OllamaMessage message) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record OllamaMessage(String role, String content) {
    }
}
