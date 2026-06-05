package com.messenger.app.message.controller;

import com.messenger.app.common.dto.PageResponse;
import com.messenger.app.message.dto.EditMessageRequest;
import com.messenger.app.message.dto.ForwardMessageRequest;
import com.messenger.app.message.dto.MessageDto;
import com.messenger.app.message.dto.SendMessageRequest;
import com.messenger.app.message.service.MessageService;
import com.messenger.app.notification.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class MessageController {

    private final MessageService messageService;
    private final SimpMessagingTemplate messagingTemplate;
    private final NotificationService notificationService;

    @GetMapping("/api/chats/{chatId}/messages")
    public ResponseEntity<PageResponse<MessageDto>> getMessages(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable String chatId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(messageService.getMessages(user.getUsername(), chatId, page, size));
    }

    @PostMapping("/api/chats/{chatId}/messages")
    public ResponseEntity<MessageDto> sendMessage(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable String chatId,
            @Valid @RequestBody SendMessageRequest request) {
        MessageDto message = messageService.sendMessage(user.getUsername(), chatId, request);
        messagingTemplate.convertAndSend("/topic/chat/" + chatId, message);
        notificationService.notifyNewMessage(user.getUsername(), message);
        return ResponseEntity.ok(message);
    }

    @PatchMapping("/api/messages/{messageId}")
    public ResponseEntity<MessageDto> editMessage(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable String messageId,
            @Valid @RequestBody EditMessageRequest request) {
        MessageDto message = messageService.editMessage(user.getUsername(), messageId, request.getContent());
        messagingTemplate.convertAndSend("/topic/chat/" + message.getChatId(), message);
        return ResponseEntity.ok(message);
    }

    @PostMapping("/api/messages/{messageId}/forward")
    public ResponseEntity<MessageDto> forwardMessage(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable String messageId,
            @Valid @RequestBody ForwardMessageRequest request) {
        MessageDto message = messageService.forwardMessage(
                user.getUsername(), messageId, request.getTargetChatId());
        messagingTemplate.convertAndSend("/topic/chat/" + message.getChatId(), message);
        notificationService.notifyNewMessage(user.getUsername(), message);
        return ResponseEntity.ok(message);
    }

    @DeleteMapping("/api/messages/{messageId}")
    public ResponseEntity<Void> deleteMessage(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable String messageId,
            @RequestParam(defaultValue = "ALL") String scope) {
        messageService.deleteMessage(user.getUsername(), messageId, scope);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/messages/{messageId}/read")
    public ResponseEntity<MessageDto> markRead(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable String messageId) {
        return ResponseEntity.ok(messageService.markAsRead(user.getUsername(), messageId));
    }

    @PostMapping("/api/chats/{chatId}/read")
    public ResponseEntity<Void> markChatRead(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable String chatId) {
        messageService.markChatAsRead(user.getUsername(), chatId);
        return ResponseEntity.noContent().build();
    }
}
