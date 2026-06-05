package com.messenger.app.ai.provider;

import org.springframework.stereotype.Component;
import org.springframework.util.StopWatch;
import com.messenger.app.ai.dto.AIResponse;

@Component
public class MockAIProvider implements AIProvider {

    @Override
    public AIResponse ask(String prompt) {
        StopWatch sw = new StopWatch();
        sw.start();

        String answer = "Mock AI ответ на запрос: \"" + prompt + "\"\n\n"
                + "Это локальный mock-провайдер без внешних API. "
                + "Для подключения Ollama установите AI_PROVIDER=ollama и запустите Ollama локально.";

        sw.stop();
        return AIResponse.builder()
                .answer(answer)
                .provider("mock")
                .durationMs(sw.getTotalTimeMillis())
                .build();
    }
}
