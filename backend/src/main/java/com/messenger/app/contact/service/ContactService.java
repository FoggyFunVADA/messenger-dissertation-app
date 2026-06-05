package com.messenger.app.contact.service;

import com.messenger.app.common.dto.PageResponse;
import com.messenger.app.common.enums.ContactStatus;
import com.messenger.app.common.exception.BadRequestException;
import com.messenger.app.common.exception.ResourceNotFoundException;
import com.messenger.app.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import com.messenger.app.contact.dto.ContactDto;
import com.messenger.app.contact.model.Contact;
import com.messenger.app.contact.repository.ContactRepository;
import com.messenger.app.user.dto.UserDto;
import com.messenger.app.user.mapper.UserMapper;

@Service
@RequiredArgsConstructor
public class ContactService {

    private final ContactRepository contactRepository;
    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public List<ContactDto> getContacts(String userId) {
        return contactRepository.findVisibleForUser(userId, PageRequest.of(0, 100))
                .stream()
                .map(c -> toDto(c, userId))
                .toList();
    }

    public PageResponse<ContactDto> getContacts(String userId, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.from(contactRepository.findVisibleForUser(userId, pageable)
                .map(c -> toDto(c, userId)));
    }

    public PageResponse<ContactDto> getOutgoingContacts(String userId, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.from(contactRepository.findByOwnerUserId(userId, pageable)
                .map(c -> toDto(c, userId)));
    }

    public PageResponse<ContactDto> getIncomingRequests(String userId, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return PageResponse.from(contactRepository.findByContactUserIdAndStatus(userId, ContactStatus.PENDING, pageable)
                .map(c -> toDto(c, userId)));
    }

    public ContactDto requestContact(String ownerUserId, String contactUserId) {
        if (ownerUserId.equals(contactUserId)) {
            throw new BadRequestException("Cannot add yourself");
        }
        if (!userRepository.existsById(contactUserId)) {
            throw new ResourceNotFoundException("User not found");
        }
        if (contactRepository.existsByOwnerUserIdAndContactUserId(ownerUserId, contactUserId)) {
            throw new BadRequestException("Contact already exists");
        }

        Contact contact = Contact.builder()
                .ownerUserId(ownerUserId)
                .contactUserId(contactUserId)
                .status(ContactStatus.PENDING)
                .createdAt(Instant.now())
                .build();
        return toDto(contactRepository.save(contact), ownerUserId);
    }

    public ContactDto acceptContact(String userId, String contactId) {
        Contact contact = contactRepository.findById(contactId)
                .orElseThrow(() -> new ResourceNotFoundException("Contact not found"));
        if (!contact.getContactUserId().equals(userId)) {
            throw new BadRequestException("Not authorized to accept this contact");
        }
        contact.setStatus(ContactStatus.ACCEPTED);
        contactRepository.save(contact);

        if (!contactRepository.existsByOwnerUserIdAndContactUserId(contact.getContactUserId(), contact.getOwnerUserId())) {
            Contact reverse = Contact.builder()
                    .ownerUserId(contact.getContactUserId())
                    .contactUserId(contact.getOwnerUserId())
                    .status(ContactStatus.ACCEPTED)
                    .createdAt(Instant.now())
                    .build();
            contactRepository.save(reverse);
        }
        return toDto(contact, userId);
    }

    public void deleteContact(String userId, String contactId) {
        Contact contact = contactRepository.findById(contactId)
                .orElseThrow(() -> new ResourceNotFoundException("Contact not found"));
        if (!contact.getOwnerUserId().equals(userId) && !contact.getContactUserId().equals(userId)) {
            throw new BadRequestException("Not authorized");
        }
        contactRepository.delete(contact);
        contactRepository.findByOwnerUserIdAndContactUserId(contact.getContactUserId(), contact.getOwnerUserId())
                .ifPresent(contactRepository::delete);
    }

    private ContactDto toDto(Contact contact, String currentUserId) {
        boolean incoming = contact.getContactUserId().equals(currentUserId);
        String otherUserId = incoming ? contact.getOwnerUserId() : contact.getContactUserId();

        return ContactDto.builder()
                .id(contact.getId())
                .status(contact.getStatus())
                .direction(incoming ? "INCOMING" : "OUTGOING")
                .createdAt(contact.getCreatedAt())
                .contact(userMapper.toDto(userRepository.findById(otherUserId).orElse(null)))
                .build();
    }
}
