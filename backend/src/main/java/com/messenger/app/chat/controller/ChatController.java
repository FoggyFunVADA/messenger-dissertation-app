package com.messenger.app.chat.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import com.messenger.app.chat.dto.ChatDto;
import com.messenger.app.chat.dto.CreateGroupRequest;
import com.messenger.app.chat.dto.UpdateGroupChatRequest;
import com.messenger.app.chat.service.ChatService;
import com.messenger.app.common.dto.PageResponse;

@RestController
@RequestMapping("/api/chats")
@RequiredArgsConstructor
public class ChatController {

    private final ChatService chatService;

    @GetMapping
    public ResponseEntity<PageResponse<ChatDto>> list(
            @AuthenticationPrincipal UserDetails user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size) {
        return ResponseEntity.ok(chatService.getUserChats(user.getUsername(), page, size));
    }

    @PostMapping("/direct/{userId}")
    public ResponseEntity<ChatDto> createDirect(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable String userId) {
        return ResponseEntity.ok(chatService.createDirectChat(user.getUsername(), userId));
    }

    @PostMapping("/group")
    public ResponseEntity<ChatDto> createGroup(
            @AuthenticationPrincipal UserDetails user,
            @Valid @RequestBody CreateGroupRequest request) {
        return ResponseEntity.ok(chatService.createGroupChat(user.getUsername(), request));
    }

    @GetMapping("/{chatId}")
    public ResponseEntity<ChatDto> get(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable String chatId) {
        return ResponseEntity.ok(chatService.getChat(user.getUsername(), chatId));
    }

    @PatchMapping("/{chatId}")
    public ResponseEntity<ChatDto> updateGroup(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable String chatId,
            @RequestBody UpdateGroupChatRequest request) {
        return ResponseEntity.ok(chatService.updateGroupChat(user.getUsername(), chatId, request));
    }

    @DeleteMapping("/{chatId}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable String chatId,
            @RequestParam(defaultValue = "ALL") String scope) {
        chatService.deleteChat(user.getUsername(), chatId, scope);
        return ResponseEntity.noContent().build();
    }
}
