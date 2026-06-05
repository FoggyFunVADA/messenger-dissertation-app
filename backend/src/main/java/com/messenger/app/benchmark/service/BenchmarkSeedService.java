package com.messenger.app.benchmark.service;

import com.messenger.app.benchmark.dto.SeedResult;
import com.messenger.app.chat.model.Chat;
import com.messenger.app.chat.repository.ChatRepository;
import com.messenger.app.common.enums.ChatType;
import com.messenger.app.common.enums.MessageType;
import com.messenger.app.contact.repository.ContactRepository;
import com.messenger.app.message.model.Message;
import com.messenger.app.message.repository.MessageRepository;
import com.messenger.app.notification.repository.NotificationRepository;
import com.messenger.app.search.service.MessageIndexService;
import com.messenger.app.user.model.User;
import com.messenger.app.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class BenchmarkSeedService {

    private static final String[] WORDS = {
            "проект", "приложение", "мессенджер", "поиск", "mongodb", "elasticsearch",
            "сообщение", "чат", "пользователь", "анализ", "данные", "benchmark",
            "spring", "react", "websocket", "postgres", "redis", "docker"
    };

    private final UserRepository userRepository;
    private final ChatRepository chatRepository;
    private final MessageRepository messageRepository;
    private final ContactRepository contactRepository;
    private final NotificationRepository notificationRepository;
    private final MessageIndexService messageIndexService;
    private final PasswordEncoder passwordEncoder;
    private final Random random = new Random();

    @Value("${app.benchmark.seed-user-prefix:benchmark_user}")
    private String seedUserPrefix;

    @Value("${app.benchmark.seed-user-password:benchmark123}")
    private String seedUserPassword;

    public SeedResult seed(int users, int chats, int messagesPerChat) {
        log.info("Seeding MongoDB + Elasticsearch: users={}, chats={}, messagesPerChat={}",
                users, chats, messagesPerChat);

        List<User> createdUsers = new ArrayList<>();
        for (int i = 0; i < users; i++) {
            int userIndex = i;
            String username = seedUserPrefix + "_" + i;
            User user = userRepository.findByUsername(username)
                    .orElseGet(() -> User.builder()
                            .username(username)
                            .email(username + "@test.local")
                            .displayName("Benchmark User " + userIndex)
                            .createdAt(Instant.now())
                            .build());

            user.setPasswordHash(passwordEncoder.encode(seedUserPassword));
            user.setUpdatedAt(Instant.now());
            user = userRepository.save(user);
            messageIndexService.indexUser(user);
            createdUsers.add(user);
        }

        List<Chat> createdChats = new ArrayList<>();
        for (int i = 0; i < chats; i++) {
            User u1 = createdUsers.get(random.nextInt(createdUsers.size()));
            User u2 = createdUsers.get(random.nextInt(createdUsers.size()));

            Chat chat = Chat.builder()
                    .type(i % 3 == 0 ? ChatType.GROUP : ChatType.DIRECT)
                    .title(i % 3 == 0 ? "Group " + i + " " + randomWord() : null)
                    .participantIds(new ArrayList<>(List.of(u1.getId(), u2.getId())))
                    .createdBy(u1.getId())
                    .createdAt(Instant.now())
                    .updatedAt(Instant.now())
                    .build();
            chat = chatRepository.save(chat);
            messageIndexService.indexChat(chat);
            createdChats.add(chat);
        }

        int totalMessages = 0;
        for (Chat chat : createdChats) {
            for (int m = 0; m < messagesPerChat; m++) {
                String senderId = chat.getParticipantIds().get(random.nextInt(chat.getParticipantIds().size()));
                Message message = Message.builder()
                        .chatId(chat.getId())
                        .senderId(senderId)
                        .content(generateMessageContent(m))
                        .type(MessageType.TEXT)
                        .readByUserIds(new ArrayList<>())
                        .createdAt(Instant.now())
                        .deleted(false)
                        .build();
                message = messageRepository.save(message);
                messageIndexService.indexMessage(message);
                totalMessages++;
            }
        }

        return SeedResult.builder()
                .usersCreated(createdUsers.size())
                .chatsCreated(createdChats.size())
                .messagesCreated(totalMessages)
                .build();
    }

    public SeedResult clearSeedData() {
        String seedPrefix = seedUserPrefix + "_";
        List<User> seedUsers = userRepository.findByUsernameStartingWith(seedPrefix);
        if (seedUsers.isEmpty()) {
            log.info("No benchmark seed users found with prefix {}", seedPrefix);
            return SeedResult.builder().build();
        }

        Set<String> seedUserIds = new HashSet<>();
        seedUsers.forEach(user -> seedUserIds.add(user.getId()));

        List<Chat> seedChats = chatRepository.findByAnyParticipantIdIn(new ArrayList<>(seedUserIds)).stream()
                .filter(chat -> chat.getParticipantIds() != null
                        && chat.getParticipantIds().stream().allMatch(seedUserIds::contains))
                .toList();
        List<String> seedChatIds = seedChats.stream().map(Chat::getId).toList();
        List<Message> seedMessages = seedChatIds.isEmpty()
                ? List.of()
                : messageRepository.findByChatIdIn(seedChatIds);

        seedMessages.forEach(message -> messageIndexService.deleteMessage(message.getId()));
        seedChats.forEach(chat -> messageIndexService.deleteChat(chat.getId()));
        seedUsers.forEach(user -> messageIndexService.deleteUser(user.getId()));

        if (!seedMessages.isEmpty()) {
            messageRepository.deleteAll(seedMessages);
        }
        if (!seedChats.isEmpty()) {
            chatRepository.deleteAll(seedChats);
        }
        contactRepository.deleteByOwnerUserIdIn(new ArrayList<>(seedUserIds));
        contactRepository.deleteByContactUserIdIn(new ArrayList<>(seedUserIds));
        notificationRepository.deleteByRecipientUserIdIn(new ArrayList<>(seedUserIds));
        userRepository.deleteAll(seedUsers);

        log.info("Cleared seed data: users={}, chats={}, messages={}",
                seedUsers.size(), seedChats.size(), seedMessages.size());

        return SeedResult.builder()
                .usersDeleted(seedUsers.size())
                .chatsDeleted(seedChats.size())
                .messagesDeleted(seedMessages.size())
                .build();
    }

    private String generateMessageContent(int index) {
        StringBuilder sb = new StringBuilder();
        int wordCount = 5 + random.nextInt(15);
        for (int i = 0; i < wordCount; i++) {
            if (i > 0) sb.append(' ');
            sb.append(WORDS[random.nextInt(WORDS.length)]);
        }
        sb.append(" #").append(index);
        return sb.toString();
    }

    private String randomWord() {
        return WORDS[random.nextInt(WORDS.length)];
    }
}
