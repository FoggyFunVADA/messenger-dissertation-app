package com.messenger.app.contact.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import com.messenger.app.common.dto.PageResponse;
import com.messenger.app.contact.dto.ContactDto;
import com.messenger.app.contact.service.ContactService;

@RestController
@RequestMapping("/api/contacts")
@RequiredArgsConstructor
public class ContactController {

    private final ContactService contactService;

    @GetMapping
    public ResponseEntity<PageResponse<ContactDto>> list(
            @AuthenticationPrincipal UserDetails user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(contactService.getContacts(user.getUsername(), page, size));
    }

    @GetMapping("/outgoing")
    public ResponseEntity<PageResponse<ContactDto>> outgoing(
            @AuthenticationPrincipal UserDetails user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(contactService.getOutgoingContacts(user.getUsername(), page, size));
    }

    @GetMapping("/incoming")
    public ResponseEntity<PageResponse<ContactDto>> incoming(
            @AuthenticationPrincipal UserDetails user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(contactService.getIncomingRequests(user.getUsername(), page, size));
    }

    @PostMapping("/request/{userId}")
    public ResponseEntity<ContactDto> request(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable String userId) {
        return ResponseEntity.ok(contactService.requestContact(user.getUsername(), userId));
    }

    @PostMapping("/accept/{contactId}")
    public ResponseEntity<ContactDto> accept(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable String contactId) {
        return ResponseEntity.ok(contactService.acceptContact(user.getUsername(), contactId));
    }

    @DeleteMapping("/{contactId}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable String contactId) {
        contactService.deleteContact(user.getUsername(), contactId);
        return ResponseEntity.noContent().build();
    }
}
