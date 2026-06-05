package com.messenger.app.user.dto;

import lombok.Data;

@Data
public class AdminUpdateUserRequest {
    private String username;
    private String email;
    private String displayName;
    private String role;
    private String password;
}
