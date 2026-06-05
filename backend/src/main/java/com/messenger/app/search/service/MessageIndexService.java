package com.messenger.app.search.service;

import com.messenger.app.chat.model.Chat;
import com.messenger.app.chat.repository.ChatRepository;
import com.messenger.app.message.model.Message;
import com.messenger.app.message.repository.MessageRepository;
import com.messenger.app.user.model.User;
import com.messenger.app.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import com.messenger.app.search.model.SearchDocument;
import com.messenger.app.search.repository.SearchDocumentRepository;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class MessageIndexService {

    private final SearchDocumentRepository searchDocumentRepository;
    private final MessageRepository messageRepository;
    private final ChatRepository chatRepository;
    private final UserRepository userRepository;

    public void indexMessage(Message message) {
        if (message.isDeleted()) return;
        SearchDocument doc = SearchDocument.builder()
                .id("message-" + message.getId())
                .entityType("MESSAGE")
                .entityId(message.getId())
                .content(message.getContent())
                .chatId(message.getChatId())
                .userId(message.getSenderId())
                .createdAt(message.getCreatedAt())
                .build();
        searchDocumentRepository.save(doc);
        log.debug("Indexed message {}", message.getId());
    }

    public void updateMessage(Message message) {
        deleteMessage("message-" + message.getId());
        if (!message.isDeleted()) {
            indexMessage(message);
        }
    }

    public void deleteMessage(String docId) {
        String id = docId.startsWith("message-") ? docId : "message-" + docId;
        searchDocumentRepository.deleteById(id);
    }

    public void deleteChat(String chatId) {
        String id = chatId.startsWith("chat-") ? chatId : "chat-" + chatId;
        searchDocumentRepository.deleteById(id);
    }

    public void deleteUser(String userId) {
        String id = userId.startsWith("user-") ? userId : "user-" + userId;
        searchDocumentRepository.deleteById(id);
    }

    public void indexChat(Chat chat) {
        SearchDocument doc = SearchDocument.builder()
                .id("chat-" + chat.getId())
                .entityType("CHAT")
                .entityId(chat.getId())
                .title(chat.getTitle())
                .content(chat.getTitle())
                .createdAt(chat.getCreatedAt())
                .build();
        searchDocumentRepository.save(doc);
    }

    public void indexUser(User user) {
        SearchDocument doc = SearchDocument.builder()
                .id("user-" + user.getId())
                .entityType("USER")
                .entityId(user.getId())
                .title(user.getDisplayName())
                .content(user.getUsername() + " " + user.getDisplayName())
                .userId(user.getId())
                .createdAt(user.getCreatedAt())
                .build();
        searchDocumentRepository.save(doc);
    }

    public void rebuildIndex() {
        log.info("Rebuilding Elasticsearch index...");
        searchDocumentRepository.deleteAll();

        userRepository.findAll().forEach(this::indexUser);
        chatRepository.findAll().forEach(this::indexChat);
        messageRepository.findAll().stream()
                .filter(m -> !m.isDeleted())
                .forEach(this::indexMessage);

        log.info("Elasticsearch index rebuild complete");
    }
}
