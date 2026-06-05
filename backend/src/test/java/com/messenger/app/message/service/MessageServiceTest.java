package com.messenger.app.message.service;

import com.messenger.app.chat.model.Chat;
import com.messenger.app.chat.service.ChatService;
import com.messenger.app.common.enums.MessageType;
import com.messenger.app.common.exception.BadRequestException;
import com.messenger.app.message.dto.MessageDto;
import com.messenger.app.message.dto.SendMessageRequest;
import com.messenger.app.message.model.Message;
import com.messenger.app.message.repository.MessageRepository;
import com.messenger.app.search.service.MessageIndexService;
import com.messenger.app.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import org.springframework.data.domain.Pageable;

/**
 * Unit: бизнес-логика сообщений без БД (Mockito).
 */
@ExtendWith(MockitoExtension.class)
class MessageServiceTest {

    @Mock
    private MessageRepository messageRepository;
    @Mock
    private ChatService chatService;
    @Mock
    private UserRepository userRepository;
    @Mock
    private MessageIndexService messageIndexService;

    @InjectMocks
    private MessageService messageService;

    @Test
    void getMessages_returnsPagedMessages() {
        Message message = Message.builder()
                .id("msg-1")
                .chatId("chat-1")
                .senderId("user-1")
                .content("Hello")
                .readByUserIds(new ArrayList<>())
                .type(MessageType.TEXT)
                .deleted(false)
                .build();

        when(chatService.getChatEntity("user-1", "chat-1")).thenReturn(Chat.builder().id("chat-1").build());
        when(messageRepository.findVisibleByChatId(eq("chat-1"), eq("user-1"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(message), PageRequest.of(0, 50), 1));
        when(userRepository.findById("user-1")).thenReturn(Optional.empty());

        var page = messageService.getMessages("user-1", "chat-1", 0, 50);

        assertEquals(1, page.getTotalElements());
        assertEquals("msg-1", page.getContent().get(0).getId());
    }

    @Test
    void sendMessage_success() {
        Chat chat = Chat.builder().id("chat-1").build();
        SendMessageRequest request = new SendMessageRequest();
        request.setContent("Hello world");

        when(chatService.getChatEntity("user-1", "chat-1")).thenReturn(chat);
        when(messageRepository.save(any(Message.class))).thenAnswer(inv -> {
            Message m = inv.getArgument(0);
            m.setId("msg-1");
            return m;
        });
        when(userRepository.findById("user-1")).thenReturn(Optional.empty());

        MessageDto dto = messageService.sendMessage("user-1", "chat-1", request);

        assertEquals("msg-1", dto.getId());
        assertEquals("Hello world", dto.getContent());
        verify(messageIndexService).indexMessage(any(Message.class));
        verify(chatService).updateLastMessage(eq(chat), eq("Hello world"));
    }

    @Test
    void sendMessage_withImageAttachment_updatesPreview() {
        Chat chat = Chat.builder().id("chat-1").build();
        SendMessageRequest request = new SendMessageRequest();
        request.setAttachmentUrl("/api/files/file-1");
        request.setType(MessageType.IMAGE);

        when(chatService.getChatEntity("user-1", "chat-1")).thenReturn(chat);
        when(messageRepository.save(any(Message.class))).thenAnswer(inv -> {
            Message m = inv.getArgument(0);
            m.setId("msg-1");
            return m;
        });
        when(userRepository.findById("user-1")).thenReturn(Optional.empty());

        MessageDto dto = messageService.sendMessage("user-1", "chat-1", request);

        assertEquals(MessageType.IMAGE, dto.getType());
        assertEquals("/api/files/file-1", dto.getAttachmentUrl());
        verify(chatService).updateLastMessage(eq(chat), eq("Изображение"));
    }

    @Test
    void deleteMessage_notOwner_throws() {
        Message message = Message.builder()
                .id("msg-1")
                .senderId("other-user")
                .build();
        when(messageRepository.findById("msg-1")).thenReturn(Optional.of(message));

        assertThrows(BadRequestException.class,
                () -> messageService.deleteMessage("user-1", "msg-1"));
    }

    @Test
    void forwardMessage_copiesContentToTargetChat() {
        Message source = Message.builder()
                .id("msg-1")
                .chatId("chat-1")
                .senderId("user-2")
                .content("Original")
                .type(MessageType.TEXT)
                .deleted(false)
                .build();
        Chat sourceChat = Chat.builder().id("chat-1").build();
        Chat targetChat = Chat.builder().id("chat-2").build();

        when(messageRepository.findById("msg-1")).thenReturn(Optional.of(source));
        when(chatService.getChatEntity("user-1", "chat-1")).thenReturn(sourceChat);
        when(chatService.getChatEntity("user-1", "chat-2")).thenReturn(targetChat);
        when(messageRepository.save(any(Message.class))).thenAnswer(inv -> {
            Message m = inv.getArgument(0);
            m.setId("msg-2");
            return m;
        });
        when(userRepository.findById("user-1")).thenReturn(Optional.empty());

        MessageDto dto = messageService.forwardMessage("user-1", "msg-1", "chat-2");

        assertEquals("chat-2", dto.getChatId());
        assertEquals("Original", dto.getContent());
        verify(messageIndexService).indexMessage(any(Message.class));
        verify(chatService).updateLastMessage(eq(targetChat), eq("Original"));
    }

    @Test
    void markAsRead_addsUserToReadList() {
        Message message = Message.builder()
                .id("msg-1")
                .chatId("chat-1")
                .senderId("user-2")
                .readByUserIds(new ArrayList<>())
                .type(MessageType.TEXT)
                .build();

        when(messageRepository.findById("msg-1")).thenReturn(Optional.of(message));
        when(chatService.getChatEntity("user-1", "chat-1")).thenReturn(Chat.builder().id("chat-1").build());
        when(messageRepository.save(any(Message.class))).thenAnswer(inv -> inv.getArgument(0));
        when(userRepository.findById("user-2")).thenReturn(Optional.empty());

        MessageDto dto = messageService.markAsRead("user-1", "msg-1");

        assertTrue(dto.getReadByUserIds().contains("user-1"));
    }
}
