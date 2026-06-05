package com.messenger.app.chat.repository;

import com.messenger.app.chat.model.Chat;
import com.messenger.app.common.enums.ChatType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ChatRepository extends MongoRepository<Chat, String> {
    List<Chat> findByParticipantIdsContaining(String userId);
    Page<Chat> findByParticipantIdsContaining(String userId, Pageable pageable);
    @Query("{ 'participantIds': ?0, 'hiddenForUserIds': { $ne: ?0 } }")
    Page<Chat> findVisibleForUser(String userId, Pageable pageable);
    Optional<Chat> findByTypeAndParticipantIdsContainingAndParticipantIdsContaining(
            ChatType type, String user1, String user2);
    @Query("{ 'type': 'DIRECT', 'participantIds': { $all: [?0, ?1] } }")
    Optional<Chat> findDirectChatBetween(String user1, String user2);
    List<Chat> findByTitleContainingIgnoreCase(String title);
    @Query("{ 'participantIds': { $in: ?0 } }")
    List<Chat> findByAnyParticipantIdIn(List<String> participantIds);
}
