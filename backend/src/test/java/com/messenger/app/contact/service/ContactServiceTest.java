package com.messenger.app.contact.service;

import com.messenger.app.common.enums.ContactStatus;
import com.messenger.app.common.exception.BadRequestException;
import com.messenger.app.contact.dto.ContactDto;
import com.messenger.app.contact.model.Contact;
import com.messenger.app.contact.repository.ContactRepository;
import com.messenger.app.user.dto.UserDto;
import com.messenger.app.user.mapper.UserMapper;
import com.messenger.app.user.model.User;
import com.messenger.app.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ContactServiceTest {

    @Mock
    private ContactRepository contactRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private ContactService contactService;

    @Test
    void requestContact_success() {
        when(userRepository.existsById("user-2")).thenReturn(true);
        when(contactRepository.existsByOwnerUserIdAndContactUserId("user-1", "user-2")).thenReturn(false);
        when(contactRepository.save(any(Contact.class))).thenAnswer(inv -> {
            Contact c = inv.getArgument(0);
            c.setId("contact-1");
            return c;
        });
        when(userRepository.findById("user-2")).thenReturn(Optional.of(
                User.builder().id("user-2").displayName("Bob").build()));

        ContactDto dto = contactService.requestContact("user-1", "user-2");

        assertEquals("contact-1", dto.getId());
        assertEquals(ContactStatus.PENDING, dto.getStatus());
    }

    @Test
    void requestContact_self_throws() {
        assertThrows(BadRequestException.class,
                () -> contactService.requestContact("user-1", "user-1"));
    }

    @Test
    void acceptContact_createsReverseContact() {
        Contact contact = Contact.builder()
                .id("contact-1")
                .ownerUserId("user-1")
                .contactUserId("user-2")
                .status(ContactStatus.PENDING)
                .build();

        when(contactRepository.findById("contact-1")).thenReturn(Optional.of(contact));
        when(contactRepository.existsByOwnerUserIdAndContactUserId("user-2", "user-1")).thenReturn(false);
        when(userRepository.findById("user-1")).thenReturn(Optional.of(
                User.builder().id("user-1").displayName("Alice").build()));

        ContactDto dto = contactService.acceptContact("user-2", "contact-1");

        assertEquals(ContactStatus.ACCEPTED, dto.getStatus());
        assertEquals("INCOMING", dto.getDirection());
        verify(contactRepository, times(2)).save(any(Contact.class));
    }

    @Test
    void getIncomingRequests_returnsPendingRequestsForCurrentUser() {
        Contact contact = Contact.builder()
                .id("contact-1")
                .ownerUserId("user-1")
                .contactUserId("user-2")
                .status(ContactStatus.PENDING)
                .build();

        when(contactRepository.findByContactUserIdAndStatus(eq("user-2"), eq(ContactStatus.PENDING), any()))
                .thenReturn(new PageImpl<>(List.of(contact), PageRequest.of(0, 50), 1));
        when(userRepository.findById("user-1")).thenReturn(Optional.of(
                User.builder().id("user-1").displayName("Alice").build()));
        when(userMapper.toDto(any(User.class))).thenAnswer(inv -> {
            User user = inv.getArgument(0);
            return UserDto.builder().id(user.getId()).displayName(user.getDisplayName()).build();
        });

        var page = contactService.getIncomingRequests("user-2", 0, 50);

        assertEquals(1, page.getTotalElements());
        assertEquals("INCOMING", page.getContent().get(0).getDirection());
        assertEquals("user-1", page.getContent().get(0).getContact().getId());
    }

    @Test
    void getOutgoingContacts_returnsSentRequestsAndAcceptedContacts() {
        Contact contact = Contact.builder()
                .id("contact-1")
                .ownerUserId("user-1")
                .contactUserId("user-2")
                .status(ContactStatus.PENDING)
                .build();

        when(contactRepository.findByOwnerUserId(eq("user-1"), any()))
                .thenReturn(new PageImpl<>(List.of(contact), PageRequest.of(0, 50), 1));
        when(userRepository.findById("user-2")).thenReturn(Optional.of(
                User.builder().id("user-2").displayName("Bob").build()));
        when(userMapper.toDto(any(User.class))).thenAnswer(inv -> {
            User user = inv.getArgument(0);
            return UserDto.builder().id(user.getId()).displayName(user.getDisplayName()).build();
        });

        var page = contactService.getOutgoingContacts("user-1", 0, 50);

        assertEquals(1, page.getTotalElements());
        assertEquals("OUTGOING", page.getContent().get(0).getDirection());
        assertEquals(ContactStatus.PENDING, page.getContent().get(0).getStatus());
    }
}
