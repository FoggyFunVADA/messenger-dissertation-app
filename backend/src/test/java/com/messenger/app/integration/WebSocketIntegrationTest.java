package com.messenger.app.integration;

import com.messenger.app.auth.service.JwtService;
import com.messenger.app.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * WebSocket STOMP подключение тестируется в {@link com.messenger.app.websocket.controller.ChatWebSocketControllerTest}.
 * Здесь проверяем JWT, необходимый для WS-аутентификации, в контексте Spring Boot.
 */
class WebSocketIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private JwtService jwtService;

    @Test
    void jwtService_generatesValidTokenForWebSocket() {
        String token = jwtService.generateToken("ws-user-1");
        assertNotNull(token);
        assertFalse(token.isBlank());

        UserDetails userDetails = new User("ws-user-1", "pass", List.of());
        assertTrue(jwtService.isTokenValid(token, userDetails));
        assertEquals("ws-user-1", jwtService.extractUserId(token));
    }
}
