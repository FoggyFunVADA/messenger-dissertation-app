package com.messenger.app.integration;

import com.messenger.app.auth.dto.AuthResponse;
import com.messenger.app.auth.dto.RegisterRequest;
import com.messenger.app.chat.dto.ChatDto;
import com.messenger.app.common.dto.PageResponse;
import com.messenger.app.contact.dto.ContactDto;
import com.messenger.app.message.dto.MessageDto;
import com.messenger.app.message.dto.SendMessageRequest;
import com.messenger.app.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.core.ParameterizedTypeReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Сквозной сценарий: регистрация → контакт → личный чат → отправка и чтение сообщения (MongoDB через Testcontainers).
 */
@DisplayName("Интеграция: полный пользовательский сценарий")
class MessengerFlowIntegrationTest extends AbstractIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    private String baseUrl;
    private String token1;
    private String token2;
    private String userId1;
    private String userId2;

    @BeforeEach
    void setUp() {
        baseUrl = "http://localhost:" + port;

        RegisterRequest user1 = new RegisterRequest();
        user1.setUsername("alice_" + System.nanoTime());
        user1.setEmail("alice_" + System.nanoTime() + "@test.com");
        user1.setPassword("password123");
        user1.setDisplayName("Alice");

        RegisterRequest user2 = new RegisterRequest();
        user2.setUsername("bob_" + System.nanoTime());
        user2.setEmail("bob_" + System.nanoTime() + "@test.com");
        user2.setPassword("password123");
        user2.setDisplayName("Bob");

        AuthResponse auth1 = restTemplate.postForObject(baseUrl + "/api/auth/register", user1, AuthResponse.class);
        AuthResponse auth2 = restTemplate.postForObject(baseUrl + "/api/auth/register", user2, AuthResponse.class);

        assertNotNull(auth1);
        assertNotNull(auth2);
        token1 = auth1.getToken();
        token2 = auth2.getToken();
        userId1 = auth1.getUserId();
        userId2 = auth2.getUserId();
    }

    @Test
    void fullFlow_registerCreateChatSendMessage() {
        HttpHeaders headers = authHeaders(token1);
        ResponseEntity<ContactDto> requestResponse = restTemplate.exchange(
                baseUrl + "/api/contacts/request/" + userId2,
                HttpMethod.POST,
                new HttpEntity<>(headers),
                ContactDto.class);

        assertEquals(HttpStatus.OK, requestResponse.getStatusCode());
        assertNotNull(requestResponse.getBody());

        ResponseEntity<PageResponse<ContactDto>> incomingResponse = restTemplate.exchange(
                baseUrl + "/api/contacts/incoming",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders(token2)),
                new ParameterizedTypeReference<>() {});

        assertEquals(HttpStatus.OK, incomingResponse.getStatusCode());
        assertNotNull(incomingResponse.getBody());
        ContactDto incomingRequest = incomingResponse.getBody().getContent().stream()
                .filter(contact -> contact.getContact() != null && userId1.equals(contact.getContact().getId()))
                .findFirst()
                .orElseThrow();

        ResponseEntity<ContactDto> acceptResponse = restTemplate.exchange(
                baseUrl + "/api/contacts/accept/" + incomingRequest.getId(),
                HttpMethod.POST,
                new HttpEntity<>(authHeaders(token2)),
                ContactDto.class);

        assertEquals(HttpStatus.OK, acceptResponse.getStatusCode());

        ResponseEntity<ChatDto> chatResponse = restTemplate.exchange(
                baseUrl + "/api/chats/direct/" + userId2,
                HttpMethod.POST,
                new HttpEntity<>(headers),
                ChatDto.class);

        assertEquals(HttpStatus.OK, chatResponse.getStatusCode());
        assertNotNull(chatResponse.getBody());
        String chatId = chatResponse.getBody().getId();

        SendMessageRequest msg = new SendMessageRequest();
        msg.setContent("Integration test message");

        ResponseEntity<MessageDto> msgResponse = restTemplate.exchange(
                baseUrl + "/api/chats/" + chatId + "/messages",
                HttpMethod.POST,
                new HttpEntity<>(msg, headers),
                MessageDto.class);

        assertEquals(HttpStatus.OK, msgResponse.getStatusCode());
        assertNotNull(msgResponse.getBody());
        assertEquals("Integration test message", msgResponse.getBody().getContent());

        ResponseEntity<String> listResponse = restTemplate.exchange(
                baseUrl + "/api/chats/" + chatId + "/messages",
                HttpMethod.GET,
                new HttpEntity<>(authHeaders(token2)),
                String.class);

        assertEquals(HttpStatus.OK, listResponse.getStatusCode());
        assertNotNull(listResponse.getBody());
        assertTrue(listResponse.getBody().contains("Integration test message"));
    }

    private HttpHeaders authHeaders(String token) {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }
}
