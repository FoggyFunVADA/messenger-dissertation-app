package com.messenger.app.chat.dto;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class CreateGroupRequest {
    private String title;
    private String avatarUrl;
    private List<String> participantIds = new ArrayList<>();
}
