package com.messenger.app.benchmark.service;

import com.messenger.app.chat.model.Chat;
import com.messenger.app.chat.repository.ChatRepository;
import com.messenger.app.contact.repository.ContactRepository;
import com.messenger.app.message.model.Message;
import com.messenger.app.message.repository.MessageRepository;
import com.messenger.app.notification.repository.NotificationRepository;
import com.messenger.app.search.service.MessageIndexService;
import com.messenger.app.user.model.User;
import com.messenger.app.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

/**
 * Unit: seed создаёт пользователей с префиксом {@code benchmark_user_*};
 * clear удаляет Mongo + вызовы индекса ES, не трогает чаты со сторонними участниками.
 */
@ExtendWith(MockitoExtension.class)
class BenchmarkSeedServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private ChatRepository chatRepository;
    @Mock
    private MessageRepository messageRepository;
    @Mock
    private ContactRepository contactRepository;
    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private MessageIndexService messageIndexService;
    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private BenchmarkSeedService seedService;

    @Test
    void seed_usesFixedBenchmarkUsers() {
        ReflectionTestUtils.setField(seedService, "seedUserPrefix", "benchmark_user");
        ReflectionTestUtils.setField(seedService, "seedUserPassword", "benchmark123");

        when(userRepository.findByUsername(any())).thenReturn(Optional.empty());
        when(passwordEncoder.encode("benchmark123")).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User user = inv.getArgument(0);
            user.setId(user.getUsername() + "_id");
            return user;
        });
        when(chatRepository.save(any(Chat.class))).thenAnswer(inv -> {
            Chat chat = inv.getArgument(0);
            chat.setId("chat-1");
            return chat;
        });
        when(messageRepository.save(any(Message.class))).thenAnswer(inv -> {
            Message message = inv.getArgument(0);
            message.setId("message-1");
            return message;
        });

        seedService.seed(2, 1, 1);

        ArgumentCaptor<User> users = ArgumentCaptor.forClass(User.class);
        verify(userRepository, times(2)).save(users.capture());
        assertEquals("benchmark_user_0", users.getAllValues().get(0).getUsername());
        assertEquals("benchmark_user_1", users.getAllValues().get(1).getUsername());
        verify(messageIndexService, times(2)).indexUser(any());
        verify(messageIndexService).indexChat(any());
        verify(messageIndexService).indexMessage(any());
    }

    @Test
    void clearSeedData_removesMongoAndElasticIndexEntries() {
        ReflectionTestUtils.setField(seedService, "seedUserPrefix", "benchmark_user");

        User seedUser1 = User.builder().id("seed-1").username("benchmark_user_0").build();
        User seedUser2 = User.builder().id("seed-2").username("benchmark_user_1").build();
        Chat seedChat = Chat.builder()
                .id("chat-1")
                .participantIds(List.of("seed-1", "seed-2"))
                .build();
        Message seedMessage = Message.builder().id("msg-1").chatId("chat-1").build();

        when(userRepository.findByUsernameStartingWith("benchmark_user_"))
                .thenReturn(List.of(seedUser1, seedUser2));
        when(chatRepository.findByAnyParticipantIdIn(anyList()))
                .thenReturn(List.of(seedChat));
        when(messageRepository.findByChatIdIn(List.of("chat-1"))).thenReturn(List.of(seedMessage));

        var result = seedService.clearSeedData();

        verify(messageIndexService).deleteMessage("msg-1");
        verify(messageIndexService).deleteChat("chat-1");
        verify(messageIndexService).deleteUser("seed-1");
        verify(messageIndexService).deleteUser("seed-2");
        verify(messageRepository).deleteAll(List.of(seedMessage));
        verify(chatRepository).deleteAll(List.of(seedChat));
        verify(contactRepository).deleteByOwnerUserIdIn(anyList());
        verify(contactRepository).deleteByContactUserIdIn(anyList());
        verify(notificationRepository).deleteByRecipientUserIdIn(anyList());
        verify(userRepository).deleteAll(List.of(seedUser1, seedUser2));
        assertEquals(2, result.getUsersDeleted());
        assertEquals(1, result.getChatsDeleted());
        assertEquals(1, result.getMessagesDeleted());
    }

    @Test
    void clearSeedData_skipsChatsWithNonSeedParticipants() {
        ReflectionTestUtils.setField(seedService, "seedUserPrefix", "benchmark_user");

        User seedUser = User.builder().id("seed-1").username("benchmark_user_0").build();
        Chat mixedChat = Chat.builder()
                .id("chat-mixed")
                .participantIds(List.of("seed-1", "real-user"))
                .build();

        when(userRepository.findByUsernameStartingWith("benchmark_user_"))
                .thenReturn(List.of(seedUser));
        when(chatRepository.findByAnyParticipantIdIn(anyList())).thenReturn(List.of(mixedChat));

        var result = seedService.clearSeedData();

        verify(chatRepository, never()).deleteAll(any());
        verify(messageRepository, never()).deleteAll(any());
        assertEquals(1, result.getUsersDeleted());
        assertEquals(0, result.getChatsDeleted());
    }
}
