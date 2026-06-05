package com.messenger.app.message.model;

import com.messenger.app.common.enums.MessageType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.index.TextIndexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "messages")
public class Message {

    @Id
    private String id;

    @Indexed
    private String chatId;

    private String senderId;

    @TextIndexed
    private String content;

    private MessageType type;

    private String attachmentUrl;
    private String attachmentName;
    private String attachmentContentType;

    @Builder.Default
    private List<String> readByUserIds = new ArrayList<>();

    @Builder.Default
    private List<String> deletedForUserIds = new ArrayList<>();

    @CreatedDate
    private Instant createdAt;

    private Instant editedAt;

    @Builder.Default
    private boolean deleted = false;

    private Instant deletedAt;
}
