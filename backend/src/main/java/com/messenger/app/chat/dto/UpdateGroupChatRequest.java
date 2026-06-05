package com.messenger.app.chat.dto;

import lombok.Data;

@Data
public class UpdateGroupChatRequest {
    private String title;
    private String avatarUrl;
}
