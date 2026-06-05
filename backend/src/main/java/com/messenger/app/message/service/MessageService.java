package com.messenger.app.message.service;

import com.messenger.app.chat.model.Chat;
import com.messenger.app.common.dto.PageResponse;
import com.messenger.app.common.enums.MessageType;
import com.messenger.app.common.exception.BadRequestException;
import com.messenger.app.common.exception.ResourceNotFoundException;
import com.messenger.app.search.service.MessageIndexService;
import com.messenger.app.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import com.messenger.app.chat.service.ChatService;
import com.messenger.app.message.dto.MessageDto;
import com.messenger.app.message.dto.SendMessageRequest;
import com.messenger.app.message.model.Message;
import com.messenger.app.message.repository.MessageRepository;

@Service
@RequiredArgsConstructor
public class MessageService {

    private final MessageRepository messageRepository;
    private final ChatService chatService;
    private final UserRepository userRepository;
    private final MessageIndexService messageIndexService;

    public PageResponse<MessageDto> getMessages(String userId, String chatId, int page, int size) {
        chatService.getChatEntity(userId, chatId);
        Page<Message> messages = messageRepository.findVisibleByChatId(
                chatId, userId, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        return PageResponse.from(messages.map(this::toDto));
    }

    public MessageDto sendMessage(String userId, String chatId, SendMessageRequest request) {
        Chat chat = chatService.getChatEntity(userId, chatId);
        if ((request.getContent() == null || request.getContent().isBlank())
                && (request.getAttachmentUrl() == null || request.getAttachmentUrl().isBlank())) {
            throw new BadRequestException("Message content or attachment is required");
        }

        MessageType type = request.getType() != null ? request.getType() : detectType(request);

        Message message = Message.builder()
                .chatId(chatId)
                .senderId(userId)
                .content(request.getContent() != null ? request.getContent() : "")
                .type(type)
                .attachmentUrl(request.getAttachmentUrl())
                .attachmentName(request.getAttachmentName())
                .attachmentContentType(request.getAttachmentContentType())
                .readByUserIds(new ArrayList<>(List.of(userId)))
                .createdAt(Instant.now())
                .deleted(false)
                .build();

        message = messageRepository.save(message);
        chatService.updateLastMessage(chat, previewFor(message));
        messageIndexService.indexMessage(message);

        return toDto(message);
    }

    public MessageDto editMessage(String userId, String messageId, String content) {
        if (content == null || content.isBlank()) {
            throw new BadRequestException("Message content is required");
        }
        Message message = getOwnedMessage(userId, messageId);
        if (message.isDeleted()) {
            throw new BadRequestException("Cannot edit deleted message");
        }
        message.setContent(content.trim());
        message.setEditedAt(Instant.now());
        message = messageRepository.save(message);
        messageIndexService.updateMessage(message);
        return toDto(message);
    }

    public MessageDto forwardMessage(String userId, String messageId, String targetChatId) {
        Message source = getEntity(messageId);
        chatService.getChatEntity(userId, source.getChatId());
        if (source.isDeleted()) {
            throw new BadRequestException("Cannot forward deleted message");
        }
        if (source.getChatId().equals(targetChatId)) {
            throw new BadRequestException("Choose another chat to forward");
        }

        Chat targetChat = chatService.getChatEntity(userId, targetChatId);
        MessageType type = source.getType() != null ? source.getType() : MessageType.TEXT;

        Message forwarded = Message.builder()
                .chatId(targetChatId)
                .senderId(userId)
                .content(source.getContent() != null ? source.getContent() : "")
                .type(type)
                .attachmentUrl(source.getAttachmentUrl())
                .attachmentName(source.getAttachmentName())
                .attachmentContentType(source.getAttachmentContentType())
                .readByUserIds(new ArrayList<>(List.of(userId)))
                .createdAt(Instant.now())
                .deleted(false)
                .build();

        forwarded = messageRepository.save(forwarded);
        chatService.updateLastMessage(targetChat, previewFor(forwarded));
        messageIndexService.indexMessage(forwarded);
        return toDto(forwarded);
    }

    public void deleteMessage(String userId, String messageId) {
        deleteMessage(userId, messageId, "ALL");
    }

    public void deleteMessage(String userId, String messageId, String scope) {
        if ("ME".equalsIgnoreCase(scope)) {
            Message message = getEntity(messageId);
            chatService.getChatEntity(userId, message.getChatId());
            ensureDeletedForList(message);
            if (!message.getDeletedForUserIds().contains(userId)) {
                message.getDeletedForUserIds().add(userId);
                messageRepository.save(message);
            }
            return;
        }
        Message message = getOwnedMessage(userId, messageId);
        message.setDeleted(true);
        message.setDeletedAt(Instant.now());
        messageRepository.save(message);
        messageIndexService.deleteMessage(message.getId());
    }

    public MessageDto markAsRead(String userId, String messageId) {
        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException("Message not found"));
        chatService.getChatEntity(userId, message.getChatId());
        if (!message.getReadByUserIds().contains(userId)) {
            message.getReadByUserIds().add(userId);
            message = messageRepository.save(message);
        }
        return toDto(message);
    }

    public void markChatAsRead(String userId, String chatId) {
        chatService.getChatEntity(userId, chatId);
        List<Message> unreadMessages = messageRepository
                .findByChatIdAndDeletedFalseAndSenderIdNotAndReadByUserIdsNotContaining(chatId, userId, userId);
        unreadMessages.forEach(message -> message.getReadByUserIds().add(userId));
        messageRepository.saveAll(unreadMessages);
    }

    public Message getEntity(String messageId) {
        return messageRepository.findById(messageId)
                .orElseThrow(() -> new ResourceNotFoundException("Message not found"));
    }

    private Message getOwnedMessage(String userId, String messageId) {
        Message message = getEntity(messageId);
        if (!message.getSenderId().equals(userId)) {
            throw new BadRequestException("Not message owner");
        }
        return message;
    }

    private MessageDto toDto(Message message) {
        ensureDeletedForList(message);
        var sender = userRepository.findById(message.getSenderId());
        String senderName = sender.map(u -> u.getDisplayName()).orElse("Unknown");
        String senderAvatarUrl = sender.map(u -> u.getAvatarUrl()).orElse(null);
        return MessageDto.builder()
                .id(message.getId())
                .chatId(message.getChatId())
                .senderId(message.getSenderId())
                .senderName(senderName)
                .senderAvatarUrl(senderAvatarUrl)
                .content(message.getContent())
                .type(message.getType())
                .attachmentUrl(message.getAttachmentUrl())
                .attachmentName(message.getAttachmentName())
                .attachmentContentType(message.getAttachmentContentType())
                .readByUserIds(message.getReadByUserIds())
                .deletedForUserIds(message.getDeletedForUserIds())
                .createdAt(message.getCreatedAt())
                .editedAt(message.getEditedAt())
                .deleted(message.isDeleted())
                .build();
    }

    private String truncate(String content) {
        if (content == null) return "";
        return content.length() > 100 ? content.substring(0, 100) + "..." : content;
    }

    private String previewFor(Message message) {
        if (message.getType() == MessageType.IMAGE) {
            return "Изображение";
        }
        if (message.getType() == MessageType.FILE) {
            return message.getAttachmentName() != null ? message.getAttachmentName() : "Файл";
        }
        return truncate(message.getContent());
    }

    private MessageType detectType(SendMessageRequest request) {
        if (request.getAttachmentUrl() == null) {
            return MessageType.TEXT;
        }
        String contentType = request.getAttachmentContentType();
        return contentType != null && contentType.startsWith("image/") ? MessageType.IMAGE : MessageType.FILE;
    }

    private void ensureDeletedForList(Message message) {
        if (message.getDeletedForUserIds() == null) {
            message.setDeletedForUserIds(new ArrayList<>());
        }
    }
}
