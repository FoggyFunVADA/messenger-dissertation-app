package com.messenger.app.notification.dto;

import com.messenger.app.notification.model.NotificationType;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class NotificationDto {
    private String id;
    private NotificationType type;
    private String title;
    private String body;
    private String chatId;
    private String messageId;
    private boolean read;
    private Instant createdAt;
}
