package com.messenger.app.ai.provider;

import com.messenger.app.ai.dto.AIResponse;

public interface AIProvider {
    AIResponse ask(String prompt);
}
