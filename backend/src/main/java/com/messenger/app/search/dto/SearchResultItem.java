package com.messenger.app.search.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class SearchResultItem {
    private String entityType;
    private String entityId;
    private String title;
    private String content;
    private String chatId;
    private String userId;
    private Instant createdAt;
    private String highlight;
}
