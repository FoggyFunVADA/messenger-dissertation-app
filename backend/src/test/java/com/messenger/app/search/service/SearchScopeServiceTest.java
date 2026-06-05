package com.messenger.app.search.service;

import com.messenger.app.chat.model.Chat;
import com.messenger.app.chat.repository.ChatRepository;
import com.messenger.app.common.enums.UserRole;
import com.messenger.app.user.model.User;
import com.messenger.app.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SearchScopeServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private ChatRepository chatRepository;

    @InjectMocks
    private SearchScopeService searchScopeService;

    @Test
    void benchmarkChatIds_collectsChatsForSeedUsers() {
        ReflectionTestUtils.setField(searchScopeService, "seedUserPrefix", "benchmark_user");
        User seedUser = User.builder().id("seed-1").username("benchmark_user_0").build();
        Chat seedChat = Chat.builder().id("chat-1").participantIds(List.of("seed-1")).build();

        when(userRepository.findByUsernameStartingWith("benchmark_user_")).thenReturn(List.of(seedUser));
        when(chatRepository.findByAnyParticipantIdIn(List.of("seed-1"))).thenReturn(List.of(seedChat));

        Set<String> chatIds = searchScopeService.benchmarkChatIds();

        assertEquals(Set.of("chat-1"), chatIds);
    }

    @Test
    void isAdmin_detectsAdminRole() {
        User admin = User.builder().id("admin-1").role(UserRole.ADMIN).build();
        when(userRepository.findById("admin-1")).thenReturn(Optional.of(admin));

        assertTrue(searchScopeService.isAdmin("admin-1"));
        assertFalse(searchScopeService.isAdmin("user-1"));
    }
}
