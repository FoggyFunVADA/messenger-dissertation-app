package com.messenger.app.ai.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import com.messenger.app.ai.dto.AIResponse;
import com.messenger.app.ai.dto.AIStatusResponse;
import com.messenger.app.ai.dto.ChatRequest;
import com.messenger.app.ai.service.AIService;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AIController {

    private final AIService aiService;

    @PostMapping("/chat")
    public ResponseEntity<AIResponse> chat(
            @AuthenticationPrincipal UserDetails user,
            @RequestBody ChatRequest request) {
        return ResponseEntity.ok(aiService.chat(user.getUsername(), request.getQuery()));
    }

    @GetMapping("/status")
    public ResponseEntity<AIStatusResponse> status() {
        return ResponseEntity.ok(aiService.status());
    }
}
