package com.messenger.app.ai.provider;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StopWatch;
import org.springframework.web.client.RestClient;

import java.util.Map;
import com.messenger.app.ai.dto.AIResponse;

@Slf4j
@Component
@ConditionalOnProperty(name = "app.ai.provider", havingValue = "ollama")
public class OllamaAIProvider implements AIProvider {

    private final RestClient restClient;
    private final String model;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public OllamaAIProvider(
            @Value("${app.ai.base-url}") String baseUrl,
            @Value("${app.ai.model}") String model) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.model = model;
    }

    @Override
    public AIResponse ask(String prompt) {
        StopWatch sw = new StopWatch();
        sw.start();

        try {
            String activeModel = resolveModel();
            if (activeModel == null) {
                sw.stop();
                return AIResponse.builder()
                        .answer("В Ollama не найдены локальные модели. Выполните scripts\\setup-ai.cmd или команду: ollama pull " + model)
                        .provider("ollama-no-model")
                        .durationMs(sw.getTotalTimeMillis())
                        .build();
            }

            String body = restClient.post()
                    .uri("/api/generate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "model", activeModel,
                            "prompt", prompt,
                            "stream", false
                    ))
                    .retrieve()
                    .body(String.class);

            JsonNode node = objectMapper.readTree(body);
            String answer = node.path("response").asText("No response from Ollama");

            sw.stop();
            return AIResponse.builder()
                    .answer(answer)
                    .provider("ollama")
                    .durationMs(sw.getTotalTimeMillis())
                    .build();
        } catch (Exception e) {
            log.error("Ollama request failed: {}", e.getMessage());
            sw.stop();
            return AIResponse.builder()
                    .answer("Ollama недоступен: " + e.getMessage())
                    .provider("ollama-error")
                    .durationMs(sw.getTotalTimeMillis())
                    .build();
        }
    }

    private String resolveModel() {
        try {
            String body = restClient.get()
                    .uri("/api/tags")
                    .retrieve()
                    .body(String.class);
            JsonNode models = objectMapper.readTree(body).path("models");
            if (!models.isArray() || models.isEmpty()) {
                return null;
            }
            for (JsonNode item : models) {
                String name = item.path("name").asText();
                if (model.equals(name)) {
                    return model;
                }
            }
            String fallback = models.get(0).path("name").asText();
            log.warn("Configured Ollama model '{}' not found, using '{}'", model, fallback);
            return fallback;
        } catch (Exception e) {
            log.warn("Could not inspect Ollama models: {}", e.getMessage());
            return model;
        }
    }
}
