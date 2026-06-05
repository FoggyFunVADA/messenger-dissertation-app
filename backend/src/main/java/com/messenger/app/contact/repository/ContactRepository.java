package com.messenger.app.contact.repository;

import com.messenger.app.common.enums.ContactStatus;
import com.messenger.app.contact.model.Contact;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ContactRepository extends MongoRepository<Contact, String> {
    List<Contact> findByOwnerUserId(String ownerUserId);
    Page<Contact> findByOwnerUserId(String ownerUserId, Pageable pageable);
    List<Contact> findByContactUserIdAndStatus(String contactUserId, ContactStatus status);
    Page<Contact> findByContactUserIdAndStatus(String contactUserId, ContactStatus status, Pageable pageable);
    @Query("{ $or: [ { 'ownerUserId': ?0 }, { 'contactUserId': ?0, 'status': 'PENDING' } ] }")
    Page<Contact> findVisibleForUser(String userId, Pageable pageable);
    Optional<Contact> findByOwnerUserIdAndContactUserId(String ownerUserId, String contactUserId);
    boolean existsByOwnerUserIdAndContactUserId(String ownerUserId, String contactUserId);

    void deleteByOwnerUserIdIn(List<String> userIds);

    void deleteByContactUserIdIn(List<String> userIds);
}
