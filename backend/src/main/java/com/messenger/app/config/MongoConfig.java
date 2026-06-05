package com.messenger.app.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.config.EnableMongoAuditing;
import org.springframework.data.mongodb.repository.config.EnableMongoRepositories;

@Configuration
@EnableMongoAuditing
@EnableMongoRepositories(basePackages = {
        "com.messenger.app.user.repository",
        "com.messenger.app.contact.repository",
        "com.messenger.app.chat.repository",
        "com.messenger.app.message.repository",
        "com.messenger.app.ai.repository",
        "com.messenger.app.file.repository",
        "com.messenger.app.notification.repository"
})
public class MongoConfig {
}
