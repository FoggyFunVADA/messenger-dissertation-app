package com.messenger.app.message.repository;

import com.messenger.app.message.model.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;

public interface MessageRepository extends MongoRepository<Message, String> {
    Page<Message> findByChatIdAndDeletedFalseOrderByCreatedAtDesc(String chatId, Pageable pageable);
    @Query("{ 'chatId': ?0, 'deleted': false, 'deletedForUserIds': { $ne: ?1 } }")
    Page<Message> findVisibleByChatId(String chatId, String userId, Pageable pageable);
    List<Message> findByChatId(String chatId);
    List<Message> findByChatIdIn(List<String> chatIds);
    List<Message> findByChatIdAndDeletedFalseAndSenderIdNotAndReadByUserIdsNotContaining(
            String chatId, String senderId, String readByUserId);
    long countByChatId(String chatId);

    @Query(value = "{ 'chatId': ?0, 'deleted': false, 'senderId': { $ne: ?1 }, 'readByUserIds': { $ne: ?2 }, 'deletedForUserIds': { $ne: ?3 } }", count = true)
    long countUnreadForUser(String chatId, String currentUserId, String readByUserId, String deletedForUserId);

    @Query("{ 'deleted': false, $text: { $search: ?0 } }")
    List<Message> searchByText(String query);

    @Query("{ 'chatId': { $in: ?0 }, 'deleted': false }")
    List<Message> findByChatIdInAndDeletedFalse(List<String> chatIds, Pageable pageable);
}
