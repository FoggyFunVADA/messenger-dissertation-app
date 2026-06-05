package com.messenger.app.message.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ForwardMessageRequest {

    @NotBlank
    private String targetChatId;
}
