package com.messenger.app.search.service;

import com.messenger.app.chat.model.Chat;
import com.messenger.app.chat.repository.ChatRepository;
import com.messenger.app.common.enums.UserRole;
import com.messenger.app.user.model.User;
import com.messenger.app.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SearchScopeService {

    private final UserRepository userRepository;
    private final ChatRepository chatRepository;

    @Value("${app.benchmark.seed-user-prefix:benchmark_user}")
    private String seedUserPrefix;

    public boolean isAdmin(String userId) {
        return userRepository.findById(userId)
                .map(user -> user.getRole() == UserRole.ADMIN)
                .orElse(false);
    }

    public Set<String> userChatIds(String userId) {
        return chatRepository.findByParticipantIdsContaining(userId).stream()
                .map(Chat::getId)
                .collect(Collectors.toSet());
    }

    public Set<String> benchmarkChatIds() {
        List<User> seedUsers = userRepository.findByUsernameStartingWith(seedUserPrefix + "_");
        if (seedUsers.isEmpty()) {
            return Collections.emptySet();
        }
        List<String> seedUserIds = seedUsers.stream().map(User::getId).toList();
        return chatRepository.findByAnyParticipantIdIn(seedUserIds).stream()
                .map(Chat::getId)
                .collect(Collectors.toSet());
    }
}
