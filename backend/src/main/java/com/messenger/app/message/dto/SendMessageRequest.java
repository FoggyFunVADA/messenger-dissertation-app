package com.messenger.app.message.dto;

import com.messenger.app.common.enums.MessageType;
import lombok.Data;

@Data
public class SendMessageRequest {
    private String content;
    private MessageType type;
    private String attachmentUrl;
    private String attachmentName;
    private String attachmentContentType;
}
