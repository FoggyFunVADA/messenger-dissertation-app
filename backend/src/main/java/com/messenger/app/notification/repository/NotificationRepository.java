package com.messenger.app.notification.repository;

import com.messenger.app.notification.model.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface NotificationRepository extends MongoRepository<Notification, String> {
    Page<Notification> findByRecipientUserIdOrderByCreatedAtDesc(String recipientUserId, Pageable pageable);
    long countByRecipientUserIdAndReadFalse(String recipientUserId);
    List<Notification> findByRecipientUserIdAndReadFalse(String recipientUserId);
    List<Notification> findByRecipientUserId(String recipientUserId);

    void deleteByRecipientUserIdIn(List<String> userIds);
}
