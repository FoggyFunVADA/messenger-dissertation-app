package com.messenger.app.chat.service;

import com.messenger.app.common.enums.ChatType;
import com.messenger.app.common.enums.ContactStatus;
import com.messenger.app.common.dto.PageResponse;
import com.messenger.app.common.exception.BadRequestException;
import com.messenger.app.common.exception.ResourceNotFoundException;
import com.messenger.app.contact.repository.ContactRepository;
import com.messenger.app.message.model.Message;
import com.messenger.app.message.repository.MessageRepository;
import com.messenger.app.search.service.MessageIndexService;
import com.messenger.app.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.LinkedHashSet;
import com.messenger.app.chat.dto.ChatDto;
import com.messenger.app.chat.dto.CreateGroupRequest;
import com.messenger.app.chat.dto.UpdateGroupChatRequest;
import com.messenger.app.chat.model.Chat;
import com.messenger.app.chat.repository.ChatRepository;
import com.messenger.app.user.mapper.UserMapper;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatRepository chatRepository;
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final MessageRepository messageRepository;
    private final ContactRepository contactRepository;
    private final MessageIndexService messageIndexService;

    public PageResponse<ChatDto> getUserChats(String userId, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "updatedAt", "createdAt"));
        return PageResponse.from(chatRepository.findVisibleForUser(userId, pageable)
                .map(c -> toDto(c, userId)));
    }

    public ChatDto getChat(String userId, String chatId) {
        Chat chat = getChatEntity(userId, chatId);
        return toDto(chat, userId);
    }

    public ChatDto createDirectChat(String userId, String otherUserId) {
        if (userId.equals(otherUserId)) {
            throw new BadRequestException("Cannot create chat with yourself");
        }
        if (!userRepository.existsById(otherUserId)) {
            throw new ResourceNotFoundException("User not found");
        }
        if (!isAcceptedContact(userId, otherUserId)) {
            throw new BadRequestException("Direct chat can be created only with an accepted contact");
        }

        Optional<Chat> existing = chatRepository.findDirectChatBetween(userId, otherUserId);
        if (existing.isPresent()) {
            Chat chat = existing.get();
            ensureHiddenList(chat);
            if (chat.getHiddenForUserIds().remove(userId)) {
                chat = chatRepository.save(chat);
            }
            return toDto(chat, userId);
        }

        Chat chat = Chat.builder()
                .type(ChatType.DIRECT)
                .participantIds(new ArrayList<>(List.of(userId, otherUserId)))
                .createdBy(userId)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        return toDto(chatRepository.save(chat), userId);
    }

    private boolean isAcceptedContact(String userId, String otherUserId) {
        return contactRepository.findByOwnerUserIdAndContactUserId(userId, otherUserId)
                .filter(contact -> contact.getStatus() == ContactStatus.ACCEPTED)
                .isPresent();
    }

    public ChatDto createGroupChat(String userId, CreateGroupRequest request) {
        if (request.getTitle() == null || request.getTitle().isBlank()) {
            throw new BadRequestException("Group title is required");
        }

        List<String> participants = new ArrayList<>(new LinkedHashSet<>(request.getParticipantIds()));
        participants.removeIf(id -> id == null || id.isBlank());
        if (!participants.contains(userId)) {
            participants.add(userId);
        }
        if (participants.size() < 3) {
            throw new BadRequestException("Group chat requires at least three participants");
        }
        for (String participantId : participants) {
            if (!userRepository.existsById(participantId)) {
                throw new ResourceNotFoundException("User not found");
            }
            if (!participantId.equals(userId) && !isAcceptedContact(userId, participantId)) {
                throw new BadRequestException("Group chat participants must be accepted contacts");
            }
        }

        Chat chat = Chat.builder()
                .type(ChatType.GROUP)
                .title(request.getTitle())
                .avatarUrl(request.getAvatarUrl())
                .participantIds(participants)
                .createdBy(userId)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
        return toDto(chatRepository.save(chat), userId);
    }

    public ChatDto updateGroupChat(String userId, String chatId, UpdateGroupChatRequest request) {
        Chat chat = getChatEntity(userId, chatId);
        if (chat.getType() != ChatType.GROUP) {
            throw new BadRequestException("Only group chats can be updated");
        }
        if (!chat.getCreatedBy().equals(userId)) {
            throw new BadRequestException("Only creator can update group chat");
        }
        if (request.getTitle() != null) {
            if (request.getTitle().isBlank()) {
                throw new BadRequestException("Group title is required");
            }
            chat.setTitle(request.getTitle().trim());
        }
        if (request.getAvatarUrl() != null) {
            chat.setAvatarUrl(request.getAvatarUrl());
        }
        chat.setUpdatedAt(Instant.now());
        Chat saved = chatRepository.save(chat);
        messageIndexService.indexChat(saved);
        return toDto(saved, userId);
    }

    public void deleteChat(String userId, String chatId) {
        deleteChat(userId, chatId, "ALL");
    }

    public void deleteChat(String userId, String chatId, String scope) {
        Chat chat = getChatEntity(userId, chatId);
        ensureHiddenList(chat);
        if ("ME".equalsIgnoreCase(scope)) {
            if (!chat.getHiddenForUserIds().contains(userId)) {
                chat.getHiddenForUserIds().add(userId);
                chatRepository.save(chat);
            }
            return;
        }
        if (chat.getType() == ChatType.GROUP && !chat.getCreatedBy().equals(userId)) {
            throw new BadRequestException("Only creator can delete group chat for everyone");
        }
        List<Message> messages = messageRepository.findByChatId(chatId);
        messages.forEach(message -> messageIndexService.deleteMessage(message.getId()));
        messageRepository.deleteAll(messages);
        messageIndexService.deleteChat(chatId);
        chatRepository.delete(chat);
    }

    public Chat getChatEntity(String userId, String chatId) {
        Chat chat = chatRepository.findById(chatId)
                .orElseThrow(() -> new ResourceNotFoundException("Chat not found"));
        if (!chat.getParticipantIds().contains(userId)) {
            throw new BadRequestException("Not a participant");
        }
        return chat;
    }

    public void updateLastMessage(Chat chat, String preview) {
        chat.setLastMessagePreview(preview);
        chat.setLastMessageAt(Instant.now());
        chat.setUpdatedAt(Instant.now());
        chatRepository.save(chat);
    }

    private ChatDto toDto(Chat chat, String currentUserId) {
        ensureHiddenList(chat);
        long unread = messageRepository.countUnreadForUser(
                chat.getId(), currentUserId, currentUserId, currentUserId);

        String title = chat.getTitle();
        String avatarUrl = chat.getAvatarUrl();
        if (chat.getType() == ChatType.DIRECT) {
            var otherUser = chat.getParticipantIds().stream()
                    .filter(id -> !id.equals(currentUserId))
                    .findFirst()
                    .flatMap(userRepository::findById);
            title = otherUser.map(u -> u.getDisplayName()).orElse("Direct Chat");
            avatarUrl = otherUser.map(u -> u.getAvatarUrl()).orElse(null);
        }

        return ChatDto.builder()
                .id(chat.getId())
                .type(chat.getType())
                .title(title)
                .avatarUrl(avatarUrl)
                .participantIds(chat.getParticipantIds())
                .createdBy(chat.getCreatedBy())
                .createdAt(chat.getCreatedAt())
                .lastMessagePreview(chat.getLastMessagePreview())
                .lastMessageAt(chat.getLastMessageAt())
                .unreadCount(unread)
                .build();
    }

    private void ensureHiddenList(Chat chat) {
        if (chat.getHiddenForUserIds() == null) {
            chat.setHiddenForUserIds(new ArrayList<>());
        }
    }
}
