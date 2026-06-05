package com.messenger.app.search.controller;

import com.messenger.app.common.enums.SearchEntityType;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import com.messenger.app.search.dto.CompareResponse;
import com.messenger.app.search.dto.SearchResponse;
import com.messenger.app.search.service.MessageIndexService;
import com.messenger.app.search.service.SearchService;

@RestController
@RequestMapping("/api/search")
@RequiredArgsConstructor
public class SearchController {

    private final SearchService searchService;
    private final MessageIndexService messageIndexService;

    @GetMapping
    public ResponseEntity<SearchResponse> search(
            @AuthenticationPrincipal UserDetails user,
            @RequestParam(defaultValue = "") String query,
            @RequestParam(defaultValue = "ALL") SearchEntityType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(searchService.searchElastic(user.getUsername(), query, type, page, size));
    }

    @GetMapping("/mongo")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SearchResponse> searchMongo(
            @AuthenticationPrincipal UserDetails user,
            @RequestParam(defaultValue = "") String query,
            @RequestParam(defaultValue = "ALL") SearchEntityType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(searchService.searchMongo(user.getUsername(), query, type, page, size));
    }

    @GetMapping("/elastic")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<SearchResponse> searchElastic(
            @AuthenticationPrincipal UserDetails user,
            @RequestParam(defaultValue = "") String query,
            @RequestParam(defaultValue = "ALL") SearchEntityType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(searchService.searchElastic(user.getUsername(), query, type, page, size));
    }

    @GetMapping("/compare")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<CompareResponse> compare(
            @AuthenticationPrincipal UserDetails user,
            @RequestParam(defaultValue = "") String query,
            @RequestParam(defaultValue = "ALL") SearchEntityType type) {
        return ResponseEntity.ok(searchService.compare(user.getUsername(), query, type));
    }

    @PostMapping("/reindex")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> reindex() {
        messageIndexService.rebuildIndex();
        return ResponseEntity.ok().build();
    }
}
