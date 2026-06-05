package com.messenger.app.benchmark.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class SeedResult {
    private int usersCreated;
    private int chatsCreated;
    private int messagesCreated;
    private int usersDeleted;
    private int chatsDeleted;
    private int messagesDeleted;
}
