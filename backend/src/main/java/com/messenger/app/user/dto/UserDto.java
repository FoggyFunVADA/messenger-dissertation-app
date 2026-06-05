package com.messenger.app.user.dto;

import lombok.Builder;
import lombok.Data;

import java.time.Instant;

@Data
@Builder
public class UserDto {
    private String id;
    private String username;
    private String email;
    private String displayName;
    private String avatarUrl;
    private String role;
    private boolean blocked;
    private boolean deleted;
    private Instant createdAt;
    private Instant updatedAt;
}
