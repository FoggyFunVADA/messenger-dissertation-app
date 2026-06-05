package com.messenger.app.message.dto;

import com.messenger.app.common.enums.MessageType;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;

@Data
@Builder
public class MessageDto {
    private String id;
    private String chatId;
    private String senderId;
    private String senderName;
    private String senderAvatarUrl;
    private String content;
    private MessageType type;
    private String attachmentUrl;
    private String attachmentName;
    private String attachmentContentType;
    private List<String> readByUserIds;
    private List<String> deletedForUserIds;
    private Instant createdAt;
    private Instant editedAt;
    private boolean deleted;
}
