package com.messenger.app.search.service;

import com.messenger.app.benchmark.service.BenchmarkLoggingService;
import com.messenger.app.chat.repository.ChatRepository;
import com.messenger.app.common.enums.SearchEngine;
import com.messenger.app.common.enums.SearchEntityType;
import com.messenger.app.message.repository.MessageRepository;
import com.messenger.app.search.dto.SearchResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SearchServiceTest {

    @Mock
    private MessageRepository messageRepository;
    @Mock
    private ChatRepository chatRepository;
    @Mock
    private ElasticsearchOperations elasticsearchOperations;
    @Mock
    private BenchmarkLoggingService benchmarkLoggingService;

    @Mock
    private SearchScopeService searchScopeService;

    @InjectMocks
    private SearchService searchService;

    @Test
    void searchMongo_returnsResponseWithTiming() {
        when(searchScopeService.isAdmin("user-1")).thenReturn(false);
        when(searchScopeService.userChatIds("user-1")).thenReturn(Set.of("chat-1"));
        when(messageRepository.count()).thenReturn(100L);
        when(messageRepository.searchByText("test")).thenReturn(List.of());
        when(chatRepository.findByTitleContainingIgnoreCase("test")).thenReturn(List.of());

        SearchResponse response = searchService.searchMongo("user-1", "test", SearchEntityType.ALL);

        assertEquals(SearchEngine.MONGODB, response.getEngine());
        assertEquals("test", response.getQuery());
        assertTrue(response.getDurationMs() >= 0);
        verify(benchmarkLoggingService).logBenchmark(
                eq("user-1"), eq("test"), eq(SearchEngine.MONGODB), eq(SearchEntityType.ALL),
                anyInt(), anyLong(), eq(100L), eq(true), isNull());
    }

    @Test
    void searchElastic_returnsResponseWithTiming() {
        when(searchScopeService.isAdmin("user-1")).thenReturn(false);
        when(searchScopeService.userChatIds("user-1")).thenReturn(Set.of("chat-1"));
        when(messageRepository.count()).thenReturn(50L);
        @SuppressWarnings("unchecked")
        org.springframework.data.elasticsearch.core.SearchHits<com.messenger.app.search.model.SearchDocument> hits =
                mock(org.springframework.data.elasticsearch.core.SearchHits.class);
        when(hits.iterator()).thenReturn(List.<org.springframework.data.elasticsearch.core.SearchHit<com.messenger.app.search.model.SearchDocument>>of().iterator());
        when(elasticsearchOperations.search(
                any(org.springframework.data.elasticsearch.core.query.Query.class),
                eq(com.messenger.app.search.model.SearchDocument.class)))
                .thenReturn(hits);

        SearchResponse response = searchService.searchElastic("user-1", "hello", SearchEntityType.MESSAGE);

        assertEquals(SearchEngine.ELASTICSEARCH, response.getEngine());
        assertNotNull(response.getResults());
        verify(benchmarkLoggingService).logBenchmark(
                eq("user-1"), eq("hello"), eq(SearchEngine.ELASTICSEARCH), eq(SearchEntityType.MESSAGE),
                anyInt(), anyLong(), eq(50L), eq(true), isNull());
    }
}
