package com.messenger.app.notification.service;

import com.messenger.app.chat.model.Chat;
import com.messenger.app.chat.service.ChatService;
import com.messenger.app.common.dto.PageResponse;
import com.messenger.app.common.enums.MessageType;
import com.messenger.app.common.exception.BadRequestException;
import com.messenger.app.common.exception.ResourceNotFoundException;
import com.messenger.app.message.dto.MessageDto;
import com.messenger.app.notification.dto.NotificationDto;
import com.messenger.app.notification.model.Notification;
import com.messenger.app.notification.model.NotificationType;
import com.messenger.app.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final ChatService chatService;
    private final SimpMessagingTemplate messagingTemplate;

    public void notifyNewMessage(String senderUserId, MessageDto message) {
        Chat chat = chatService.getChatEntity(senderUserId, message.getChatId());
        chat.getParticipantIds().stream()
                .filter(participantId -> !participantId.equals(senderUserId))
                .forEach(participantId -> createAndSend(participantId, chat, message));
    }

    public PageResponse<NotificationDto> getNotifications(String userId, int page, int size) {
        return PageResponse.from(notificationRepository
                .findByRecipientUserIdOrderByCreatedAtDesc(userId, PageRequest.of(page, size))
                .map(this::toDto));
    }

    public long getUnreadCount(String userId) {
        return notificationRepository.countByRecipientUserIdAndReadFalse(userId);
    }

    public NotificationDto markAsRead(String userId, String notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!notification.getRecipientUserId().equals(userId)) {
            throw new BadRequestException("Not notification owner");
        }
        notification.setRead(true);
        return toDto(notificationRepository.save(notification));
    }

    public void markAllAsRead(String userId) {
        var notifications = notificationRepository.findByRecipientUserIdAndReadFalse(userId);
        notifications.forEach(notification -> notification.setRead(true));
        notificationRepository.saveAll(notifications);
    }

    public void deleteNotification(String userId, String notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!notification.getRecipientUserId().equals(userId)) {
            throw new BadRequestException("Not notification owner");
        }
        notificationRepository.delete(notification);
    }

    public void deleteAll(String userId) {
        notificationRepository.deleteAll(notificationRepository.findByRecipientUserId(userId));
    }

    private void createAndSend(String recipientUserId, Chat chat, MessageDto message) {
        Notification notification = notificationRepository.save(Notification.builder()
                .recipientUserId(recipientUserId)
                .type(NotificationType.NEW_MESSAGE)
                .title(chat.getTitle() != null ? chat.getTitle() : "Новое сообщение")
                .body(message.getType() == MessageType.IMAGE ? "Изображение" : message.getContent())
                .chatId(chat.getId())
                .messageId(message.getId())
                .read(false)
                .createdAt(Instant.now())
                .build());
        messagingTemplate.convertAndSendToUser(recipientUserId, "/queue/notifications", toDto(notification));
    }

    private NotificationDto toDto(Notification notification) {
        return NotificationDto.builder()
                .id(notification.getId())
                .type(notification.getType())
                .title(notification.getTitle())
                .body(notification.getBody())
                .chatId(notification.getChatId())
                .messageId(notification.getMessageId())
                .read(notification.isRead())
                .createdAt(notification.getCreatedAt())
                .build();
    }
}
