package com.messenger.app.ai.provider;

import com.messenger.app.ai.dto.AIResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MockAIProviderTest {

    @Test
    void returnsMockResponse() {
        MockAIProvider provider = new MockAIProvider();
        AIResponse response = provider.ask("Hello");
        assertNotNull(response.getAnswer());
        assertEquals("mock", response.getProvider());
        assertTrue(response.getDurationMs() >= 0);
    }
}
