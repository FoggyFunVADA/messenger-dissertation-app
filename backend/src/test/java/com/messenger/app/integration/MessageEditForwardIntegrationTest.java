package com.messenger.app.integration;

import com.messenger.app.auth.dto.AuthResponse;
import com.messenger.app.chat.dto.ChatDto;
import com.messenger.app.common.dto.PageResponse;
import com.messenger.app.contact.dto.ContactDto;
import com.messenger.app.message.dto.ForwardMessageRequest;
import com.messenger.app.message.dto.MessageDto;
import com.messenger.app.message.dto.SendMessageRequest;
import com.messenger.app.support.AbstractIntegrationTest;
import com.messenger.app.support.IntegrationTestSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Интеграционная проверка редактирования и пересылки сообщений через REST API.
 */
@DisplayName("Интеграция: редактирование и пересылка сообщений")
class MessageEditForwardIntegrationTest extends AbstractIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    private String baseUrl;
    private AuthResponse alice;
    private AuthResponse bob;
    private AuthResponse charlie;

    @BeforeEach
    void setUp() {
        baseUrl = "http://localhost:" + port;
        alice = IntegrationTestSupport.registerUser(restTemplate, baseUrl, "alice");
        bob = IntegrationTestSupport.registerUser(restTemplate, baseUrl, "bob");
        charlie = IntegrationTestSupport.registerUser(restTemplate, baseUrl, "charlie");
    }

    @Test
    @DisplayName("Автор может отредактировать своё сообщение")
    void editMessage_updatesContent() {
        acceptContact(bob, alice);
        String chatId = createDirectChat(alice, bob);
        MessageDto sent = sendMessage(alice, chatId, "Original text");

        ResponseEntity<MessageDto> editResponse = restTemplate.exchange(
                baseUrl + "/api/messages/" + sent.getId(),
                HttpMethod.PATCH,
                new HttpEntity<>(Map.of("content", "Edited text"), IntegrationTestSupport.authHeaders(alice.getToken())),
                MessageDto.class);

        assertEquals(HttpStatus.OK, editResponse.getStatusCode());
        MessageDto edited = IntegrationTestSupport.body(editResponse);
        assertEquals("Edited text", edited.getContent());
        assertNotNull(edited.getEditedAt());
    }

    @Test
    @DisplayName("Участник чата может переслать сообщение в другой свой чат")
    void forwardMessage_copiesToTargetChat() {
        acceptContact(bob, alice);
        acceptContact(charlie, alice);

        String chatWithBob = createDirectChat(alice, bob);
        String chatWithCharlie = createDirectChat(alice, charlie);

        MessageDto original = sendMessage(alice, chatWithBob, "Message to forward");

        ForwardMessageRequest forwardRequest = new ForwardMessageRequest();
        forwardRequest.setTargetChatId(chatWithCharlie);

        ResponseEntity<MessageDto> forwardResponse = restTemplate.exchange(
                baseUrl + "/api/messages/" + original.getId() + "/forward",
                HttpMethod.POST,
                new HttpEntity<>(forwardRequest, IntegrationTestSupport.authHeaders(alice.getToken())),
                MessageDto.class);

        assertEquals(HttpStatus.OK, forwardResponse.getStatusCode());
        MessageDto forwarded = IntegrationTestSupport.body(forwardResponse);
        assertEquals(chatWithCharlie, forwarded.getChatId());
        assertEquals("Message to forward", forwarded.getContent());
        assertEquals(alice.getUserId(), forwarded.getSenderId());

        ResponseEntity<PageResponse<MessageDto>> messagesInTarget = restTemplate.exchange(
                baseUrl + "/api/chats/" + chatWithCharlie + "/messages",
                HttpMethod.GET,
                new HttpEntity<>(IntegrationTestSupport.authHeaders(charlie.getToken())),
                new ParameterizedTypeReference<>() {});

        assertTrue(IntegrationTestSupport.body(messagesInTarget).getContent().stream()
                .anyMatch(m -> "Message to forward".equals(m.getContent())));
    }

    private void acceptContact(AuthResponse recipient, AuthResponse requester) {
        ResponseEntity<ContactDto> requestResponse = restTemplate.exchange(
                baseUrl + "/api/contacts/request/" + recipient.getUserId(),
                HttpMethod.POST,
                new HttpEntity<>(IntegrationTestSupport.authHeaders(requester.getToken())),
                ContactDto.class);
        assertEquals(HttpStatus.OK, requestResponse.getStatusCode());

        ResponseEntity<PageResponse<ContactDto>> incoming = restTemplate.exchange(
                baseUrl + "/api/contacts/incoming",
                HttpMethod.GET,
                new HttpEntity<>(IntegrationTestSupport.authHeaders(recipient.getToken())),
                new ParameterizedTypeReference<>() {});

        ContactDto request = IntegrationTestSupport.body(incoming).getContent().stream()
                .filter(c -> c.getContact() != null && requester.getUserId().equals(c.getContact().getId()))
                .findFirst()
                .orElseThrow();

        restTemplate.exchange(
                baseUrl + "/api/contacts/accept/" + request.getId(),
                HttpMethod.POST,
                new HttpEntity<>(IntegrationTestSupport.authHeaders(recipient.getToken())),
                ContactDto.class);
    }

    private String createDirectChat(AuthResponse creator, AuthResponse other) {
        ResponseEntity<ChatDto> chatResponse = restTemplate.exchange(
                baseUrl + "/api/chats/direct/" + other.getUserId(),
                HttpMethod.POST,
                new HttpEntity<>(IntegrationTestSupport.authHeaders(creator.getToken())),
                ChatDto.class);
        assertEquals(HttpStatus.OK, chatResponse.getStatusCode());
        return IntegrationTestSupport.body(chatResponse).getId();
    }

    private MessageDto sendMessage(AuthResponse sender, String chatId, String content) {
        SendMessageRequest msg = new SendMessageRequest();
        msg.setContent(content);

        ResponseEntity<MessageDto> response = restTemplate.exchange(
                baseUrl + "/api/chats/" + chatId + "/messages",
                HttpMethod.POST,
                new HttpEntity<>(msg, IntegrationTestSupport.authHeaders(sender.getToken())),
                MessageDto.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        return IntegrationTestSupport.body(response);
    }
}
