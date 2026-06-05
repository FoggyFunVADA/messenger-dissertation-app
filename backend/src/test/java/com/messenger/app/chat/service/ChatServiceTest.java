package com.messenger.app.chat.service;

import com.messenger.app.chat.dto.ChatDto;
import com.messenger.app.chat.model.Chat;
import com.messenger.app.chat.repository.ChatRepository;
import com.messenger.app.common.enums.ChatType;
import com.messenger.app.common.enums.ContactStatus;
import com.messenger.app.common.exception.BadRequestException;
import com.messenger.app.common.exception.ResourceNotFoundException;
import com.messenger.app.contact.model.Contact;
import com.messenger.app.contact.repository.ContactRepository;
import com.messenger.app.message.repository.MessageRepository;
import com.messenger.app.search.service.MessageIndexService;
import com.messenger.app.user.mapper.UserMapper;
import com.messenger.app.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private ChatRepository chatRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private UserMapper userMapper;
    @Mock
    private MessageRepository messageRepository;
    @Mock
    private ContactRepository contactRepository;
    @Mock
    private MessageIndexService messageIndexService;

    @InjectMocks
    private ChatService chatService;

    @Test
    void createDirectChat_success() {
        when(userRepository.existsById("user-2")).thenReturn(true);
        when(contactRepository.findByOwnerUserIdAndContactUserId("user-1", "user-2"))
                .thenReturn(Optional.of(Contact.builder().status(ContactStatus.ACCEPTED).build()));
        when(chatRepository.findDirectChatBetween("user-1", "user-2")).thenReturn(Optional.empty());
        when(messageRepository.countUnreadForUser(any(), eq("user-1"), eq("user-1"), eq("user-1"))).thenReturn(0L);
        when(chatRepository.save(any(Chat.class))).thenAnswer(inv -> {
            Chat c = inv.getArgument(0);
            c.setId("chat-1");
            return c;
        });

        ChatDto dto = chatService.createDirectChat("user-1", "user-2");

        assertNotNull(dto.getId());
        assertEquals(ChatType.DIRECT, dto.getType());
        verify(chatRepository).save(any(Chat.class));
    }

    @Test
    void createDirectChat_withSelf_throws() {
        assertThrows(BadRequestException.class,
                () -> chatService.createDirectChat("user-1", "user-1"));
    }

    @Test
    void createDirectChat_userNotFound_throws() {
        when(userRepository.existsById("missing")).thenReturn(false);

        assertThrows(ResourceNotFoundException.class,
                () -> chatService.createDirectChat("user-1", "missing"));
    }

    @Test
    void createDirectChat_withoutAcceptedContact_throws() {
        when(userRepository.existsById("user-2")).thenReturn(true);
        when(contactRepository.findByOwnerUserIdAndContactUserId("user-1", "user-2")).thenReturn(Optional.empty());

        assertThrows(BadRequestException.class,
                () -> chatService.createDirectChat("user-1", "user-2"));
    }

    @Test
    void getChatEntity_notParticipant_throws() {
        Chat chat = Chat.builder()
                .id("chat-1")
                .participantIds(new ArrayList<>(List.of("other-user")))
                .build();
        when(chatRepository.findById("chat-1")).thenReturn(Optional.of(chat));

        assertThrows(BadRequestException.class,
                () -> chatService.getChatEntity("user-1", "chat-1"));
    }

    @Test
    void deleteGroupChat_nonCreator_throws() {
        Chat chat = Chat.builder()
                .id("chat-1")
                .type(ChatType.GROUP)
                .createdBy("creator")
                .participantIds(new ArrayList<>(List.of("user-1", "creator")))
                .build();
        when(chatRepository.findById("chat-1")).thenReturn(Optional.of(chat));

        assertThrows(BadRequestException.class,
                () -> chatService.deleteChat("user-1", "chat-1"));
    }

    @Test
    void createGroupChat_successWithAcceptedContacts() {
        var request = new com.messenger.app.chat.dto.CreateGroupRequest();
        request.setTitle("Team");
        request.setParticipantIds(new ArrayList<>(List.of("user-2", "user-3")));

        when(userRepository.existsById("user-1")).thenReturn(true);
        when(userRepository.existsById("user-2")).thenReturn(true);
        when(userRepository.existsById("user-3")).thenReturn(true);
        when(contactRepository.findByOwnerUserIdAndContactUserId("user-1", "user-2"))
                .thenReturn(Optional.of(Contact.builder().status(ContactStatus.ACCEPTED).build()));
        when(contactRepository.findByOwnerUserIdAndContactUserId("user-1", "user-3"))
                .thenReturn(Optional.of(Contact.builder().status(ContactStatus.ACCEPTED).build()));
        when(messageRepository.countUnreadForUser(any(), eq("user-1"), eq("user-1"), eq("user-1"))).thenReturn(0L);
        when(chatRepository.save(any(Chat.class))).thenAnswer(inv -> {
            Chat chat = inv.getArgument(0);
            chat.setId("group-1");
            return chat;
        });

        ChatDto dto = chatService.createGroupChat("user-1", request);

        assertEquals(ChatType.GROUP, dto.getType());
        assertEquals("Team", dto.getTitle());
        verify(chatRepository).save(argThat(chat -> chat.getParticipantIds().containsAll(List.of("user-1", "user-2", "user-3"))));
    }

    @Test
    void createGroupChat_withoutAcceptedContact_throws() {
        var request = new com.messenger.app.chat.dto.CreateGroupRequest();
        request.setTitle("Team");
        request.setParticipantIds(new ArrayList<>(List.of("user-2", "user-3")));

        when(userRepository.existsById("user-2")).thenReturn(true);
        when(contactRepository.findByOwnerUserIdAndContactUserId("user-1", "user-2")).thenReturn(Optional.empty());

        assertThrows(BadRequestException.class, () -> chatService.createGroupChat("user-1", request));
    }
}
