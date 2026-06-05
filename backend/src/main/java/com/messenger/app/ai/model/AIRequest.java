package com.messenger.app.ai.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "ai_requests")
public class AIRequest {

    @Id
    private String id;

    private String userId;

    private String query;

    private String response;

    private String provider;

    @CreatedDate
    private Instant createdAt;

    private Long durationMs;
}
