package com.messenger.app.ai.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import com.messenger.app.ai.dto.AIResponse;
import com.messenger.app.ai.dto.AIStatusResponse;
import com.messenger.app.ai.model.AIRequest;
import com.messenger.app.ai.provider.AIProvider;
import com.messenger.app.ai.provider.MockAIProvider;
import com.messenger.app.ai.repository.AIRequestRepository;

@Service
@RequiredArgsConstructor
public class AIService {

    private final List<AIProvider> providers;
    private final MockAIProvider mockAIProvider;
    private final AIRequestRepository aiRequestRepository;

    @Value("${app.ai.provider:mock}")
    private String providerName;

    @Value("${app.ai.model:}")
    private String model;

    @Value("${app.ai.base-url:}")
    private String baseUrl;

    public AIResponse chat(String userId, String query) {
        AIProvider provider = providers.stream()
                .filter(p -> p.getClass().getSimpleName().toLowerCase().contains(providerName))
                .findFirst()
                .orElse(mockAIProvider);

        AIResponse response = provider.ask(query);

        AIRequest request = AIRequest.builder()
                .userId(userId)
                .query(query)
                .response(response.getAnswer())
                .provider(response.getProvider())
                .createdAt(Instant.now())
                .durationMs(response.getDurationMs())
                .build();
        aiRequestRepository.save(request);

        return response;
    }

    public AIStatusResponse status() {
        return new AIStatusResponse(providerName, model, baseUrl);
    }
}
