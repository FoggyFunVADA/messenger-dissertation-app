package com.messenger.app.chat.dto;

import com.messenger.app.common.enums.ChatType;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;

@Data
@Builder
public class ChatDto {
    private String id;
    private ChatType type;
    private String title;
    private String avatarUrl;
    private List<String> participantIds;
    private String createdBy;
    private Instant createdAt;
    private String lastMessagePreview;
    private Instant lastMessageAt;
    private long unreadCount;
}
