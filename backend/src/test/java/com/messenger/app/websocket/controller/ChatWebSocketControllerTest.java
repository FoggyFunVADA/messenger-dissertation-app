package com.messenger.app.websocket.controller;

import com.messenger.app.message.dto.MessageDto;
import com.messenger.app.message.dto.SendMessageRequest;
import com.messenger.app.message.service.MessageService;
import com.messenger.app.notification.service.NotificationService;
import com.messenger.app.websocket.dto.ChatMessagePayload;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.security.Principal;
import java.time.Instant;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatWebSocketControllerTest {

    @Mock
    private MessageService messageService;
    @Mock
    private SimpMessagingTemplate messagingTemplate;
    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private ChatWebSocketController controller;

    @Test
    void sendMessage_broadcastsToTopicAndNotifiesParticipants() {
        Principal principal = () -> "user-1";
        ChatMessagePayload payload = ChatMessagePayload.builder()
                .chatId("chat-1")
                .content("Hello via WS")
                .build();

        MessageDto messageDto = MessageDto.builder()
                .id("msg-1")
                .chatId("chat-1")
                .senderId("user-1")
                .content("Hello via WS")
                .createdAt(Instant.now())
                .build();

        when(messageService.sendMessage(eq("user-1"), eq("chat-1"), any(SendMessageRequest.class)))
                .thenReturn(messageDto);

        controller.sendMessage("chat-1", payload, principal);

        verify(messagingTemplate).convertAndSend("/topic/chat/chat-1", messageDto);
        verify(notificationService).notifyNewMessage("user-1", messageDto);
    }

    @Test
    void sendMessage_unauthorized_doesNothing() {
        ChatMessagePayload payload = ChatMessagePayload.builder().content("test").build();

        controller.sendMessage("chat-1", payload, null);

        verifyNoInteractions(messageService, messagingTemplate, notificationService);
    }
}
