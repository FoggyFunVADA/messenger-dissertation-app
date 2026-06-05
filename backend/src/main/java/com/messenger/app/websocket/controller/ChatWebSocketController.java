package com.messenger.app.websocket.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import com.messenger.app.message.dto.MessageDto;
import com.messenger.app.message.dto.SendMessageRequest;
import com.messenger.app.message.service.MessageService;
import com.messenger.app.notification.service.NotificationService;
import com.messenger.app.websocket.dto.ChatMessagePayload;

@Slf4j
@Controller
@RequiredArgsConstructor
public class ChatWebSocketController {

    private final MessageService messageService;
    private final SimpMessagingTemplate messagingTemplate;
    private final NotificationService notificationService;

    @MessageMapping("/chat/{chatId}/send")
    public void sendMessage(
            @DestinationVariable String chatId,
            @Payload ChatMessagePayload payload,
            Principal principal) {

        if (principal == null) {
            log.warn("Unauthorized WebSocket message attempt");
            return;
        }

        String userId = principal.getName();
        SendMessageRequest request = new SendMessageRequest();
        request.setContent(payload.getContent());

        MessageDto message = messageService.sendMessage(userId, chatId, request);

        messagingTemplate.convertAndSend("/topic/chat/" + chatId, message);
        notificationService.notifyNewMessage(userId, message);
    }
}
