package com.messenger.app.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.index.Index;
import org.springframework.data.mongodb.core.index.TextIndexDefinition;

import static org.springframework.data.domain.Sort.Direction.ASC;
import static org.springframework.data.domain.Sort.Direction.DESC;

@Slf4j
@Configuration
@RequiredArgsConstructor
public class MongoIndexConfig {

    private final MongoTemplate mongoTemplate;

    @Bean
    CommandLineRunner ensureTextIndexes() {
        return args -> {
            try {
                mongoTemplate.indexOps("messages")
                        .ensureIndex(new TextIndexDefinition.TextIndexDefinitionBuilder()
                                .onField("content")
                                .build());
                mongoTemplate.indexOps("messages")
                        .ensureIndex(new Index().on("chatId", ASC).on("deleted", ASC).on("createdAt", DESC));
                mongoTemplate.indexOps("messages")
                        .ensureIndex(new Index().on("chatId", ASC).on("senderId", ASC).on("readByUserIds", ASC));
                mongoTemplate.indexOps("chats")
                        .ensureIndex(new Index().on("participantIds", ASC).on("updatedAt", DESC));
                mongoTemplate.indexOps("contacts")
                        .ensureIndex(new Index().on("ownerUserId", ASC).on("createdAt", DESC));
                mongoTemplate.indexOps("contacts")
                        .ensureIndex(new Index().on("contactUserId", ASC).on("status", ASC).on("createdAt", DESC));
                mongoTemplate.indexOps("notifications")
                        .ensureIndex(new Index().on("recipientUserId", ASC).on("read", ASC).on("createdAt", DESC));
                mongoTemplate.indexOps("files")
                        .ensureIndex(new Index().on("ownerUserId", ASC).on("createdAt", DESC));
                log.info("MongoDB indexes ensured");
            } catch (Exception e) {
                log.warn("Could not create text index: {}", e.getMessage());
            }
        };
    }
}
