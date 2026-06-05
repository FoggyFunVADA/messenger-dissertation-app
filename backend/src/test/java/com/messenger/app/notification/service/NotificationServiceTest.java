package com.messenger.app.notification.service;

import com.messenger.app.chat.model.Chat;
import com.messenger.app.chat.service.ChatService;
import com.messenger.app.common.enums.MessageType;
import com.messenger.app.message.dto.MessageDto;
import com.messenger.app.notification.model.Notification;
import com.messenger.app.notification.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private ChatService chatService;
    @Mock
    private SimpMessagingTemplate messagingTemplate;

    @InjectMocks
    private NotificationService notificationService;

    @Test
    void notifyNewMessage_savesAndSendsToOtherParticipants() {
        MessageDto message = MessageDto.builder()
                .id("msg-1")
                .chatId("chat-1")
                .content("Hello")
                .type(MessageType.TEXT)
                .build();
        Chat chat = Chat.builder()
                .id("chat-1")
                .title("Team")
                .participantIds(List.of("user-1", "user-2", "user-3"))
                .build();

        when(chatService.getChatEntity("user-1", "chat-1")).thenReturn(chat);
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> {
            Notification notification = inv.getArgument(0);
            notification.setId("notification-" + notification.getRecipientUserId());
            return notification;
        });

        notificationService.notifyNewMessage("user-1", message);

        verify(notificationRepository, times(2)).save(any(Notification.class));
        verify(messagingTemplate).convertAndSendToUser(eq("user-2"), eq("/queue/notifications"), any());
        verify(messagingTemplate).convertAndSendToUser(eq("user-3"), eq("/queue/notifications"), any());
        verify(messagingTemplate, never()).convertAndSendToUser(eq("user-1"), anyString(), any());
    }
}
