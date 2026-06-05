package com.messenger.app.search.service;

import co.elastic.clients.elasticsearch._types.FieldValue;
import com.messenger.app.benchmark.service.BenchmarkLoggingService;
import com.messenger.app.chat.model.Chat;
import com.messenger.app.chat.repository.ChatRepository;
import com.messenger.app.common.enums.SearchEngine;
import com.messenger.app.common.enums.SearchEntityType;
import com.messenger.app.message.model.Message;
import com.messenger.app.message.repository.MessageRepository;
import com.messenger.app.search.dto.CompareResponse;
import com.messenger.app.search.dto.SearchResponse;
import com.messenger.app.search.dto.SearchResultItem;
import com.messenger.app.search.model.SearchDocument;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.query.HighlightQuery;
import org.springframework.data.elasticsearch.core.query.highlight.Highlight;
import org.springframework.data.elasticsearch.core.query.highlight.HighlightField;
import org.springframework.stereotype.Service;
import org.springframework.util.StopWatch;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class SearchService {

    private final MessageRepository messageRepository;
    private final ChatRepository chatRepository;
    private final ElasticsearchOperations elasticsearchOperations;
    private final BenchmarkLoggingService benchmarkLoggingService;
    private final SearchScopeService searchScopeService;

    public SearchResponse searchMongo(String userId, String query, SearchEntityType type) {
        return searchMongo(userId, query, type, 0, 50);
    }

    public SearchResponse searchMongo(String userId, String query, SearchEntityType type, int page, int size) {
        return executeSearch(userId, query, type, page, size, SearchEngine.MONGODB);
    }

    public SearchResponse searchElastic(String userId, String query, SearchEntityType type) {
        return searchElastic(userId, query, type, 0, 50);
    }

    public SearchResponse searchElastic(String userId, String query, SearchEntityType type, int page, int size) {
        return executeSearch(userId, query, type, page, size, SearchEngine.ELASTICSEARCH);
    }

    public CompareResponse compare(String userId, String query, SearchEntityType type) {
        SearchResponse mongo = searchMongo(userId, query, type);
        SearchResponse elastic = searchElastic(userId, query, type);

        SearchEngine faster = mongo.getDurationMs() <= elastic.getDurationMs()
                ? SearchEngine.MONGODB : SearchEngine.ELASTICSEARCH;

        benchmarkLoggingService.logComparison(userId, query,
                mongo.getDurationMs(), elastic.getDurationMs(),
                mongo.getResultCount(), elastic.getResultCount(), faster);

        return CompareResponse.builder()
                .query(query)
                .mongo(mongo)
                .elasticsearch(elastic)
                .fasterEngine(faster)
                .build();
    }

    private SearchResponse executeSearch(
            String userId,
            String query,
            SearchEntityType type,
            int page,
            int size,
            SearchEngine engine) {
        StopWatch sw = new StopWatch();
        sw.start();
        List<SearchResultItem> results = new ArrayList<>();
        boolean success = true;
        String error = null;
        String normalizedQuery = normalizeQuery(query);

        try {
            boolean admin = searchScopeService.isAdmin(userId);
            Set<String> scopeChatIds = admin
                    ? searchScopeService.benchmarkChatIds()
                    : searchScopeService.userChatIds(userId);
            boolean browseAll = admin && normalizedQuery.isEmpty();

            if (!admin && normalizedQuery.isEmpty()) {
                results = List.of();
            } else if (scopeChatIds.isEmpty()) {
                results = List.of();
            } else if (engine == SearchEngine.MONGODB) {
                results = searchMongoInternal(normalizedQuery, type, scopeChatIds, browseAll);
            } else {
                results = searchElasticInternal(normalizedQuery, type, scopeChatIds, browseAll);
            }
        } catch (Exception e) {
            success = false;
            error = e.getMessage();
            log.error("{} search failed: {}", engine, e.getMessage());
        }

        sw.stop();
        long durationMs = sw.getTotalTimeMillis();
        long datasetSize = messageRepository.count();

        benchmarkLoggingService.logBenchmark(userId, normalizedQuery, engine, type,
                results.size(), durationMs, datasetSize, success, error);

        log.info("{} search query='{}' type={} durationMs={} results={}", engine, normalizedQuery, type, durationMs, results.size());

        return SearchResponse.builder()
                .engine(engine)
                .query(normalizedQuery)
                .durationMs(durationMs)
                .resultCount(results.size())
                .page(page)
                .size(size)
                .totalElements(results.size())
                .totalPages(totalPages(results.size(), size))
                .first(page == 0)
                .last(isLastPage(results.size(), page, size))
                .results(pageSlice(results, page, size))
                .build();
    }

    private List<SearchResultItem> searchMongoInternal(
            String query,
            SearchEntityType type,
            Set<String> scopeChatIds,
            boolean browseAll) {
        List<SearchResultItem> results = new ArrayList<>();
        List<String> chatIds = List.copyOf(scopeChatIds);

        if (browseAll) {
            if (type == SearchEntityType.MESSAGE || type == SearchEntityType.ALL) {
                PageRequest pageable = PageRequest.of(0, 200, Sort.by(Sort.Direction.DESC, "createdAt"));
                messageRepository.findByChatIdInAndDeletedFalse(chatIds, pageable)
                        .forEach(m -> results.add(toMessageItem(m, null)));
            }
            if (type == SearchEntityType.CHAT || type == SearchEntityType.ALL) {
                chatRepository.findAllById(chatIds).stream()
                        .limit(50)
                        .forEach(c -> results.add(toChatItem(c, null)));
            }
            return results;
        }

        if (type == SearchEntityType.MESSAGE || type == SearchEntityType.ALL) {
            try {
                messageRepository.searchByText(query).stream()
                        .filter(m -> !m.isDeleted())
                        .filter(m -> scopeChatIds.contains(m.getChatId()))
                        .limit(50)
                        .forEach(m -> results.add(toMessageItem(m, null)));
            } catch (Exception e) {
                log.warn("MongoDB text search failed: {}", e.getMessage());
            }
        }

        if (type == SearchEntityType.CHAT || type == SearchEntityType.ALL) {
            chatRepository.findByTitleContainingIgnoreCase(query).stream()
                    .filter(c -> scopeChatIds.contains(c.getId()))
                    .limit(20)
                    .forEach(c -> results.add(toChatItem(c, null)));
        }

        return results;
    }

    private List<SearchResultItem> searchElasticInternal(
            String query,
            SearchEntityType type,
            Set<String> scopeChatIds,
            boolean browseAll) {
        List<SearchResultItem> results = new ArrayList<>();
        if (type == SearchEntityType.USER) {
            return results;
        }

        String entityFilter = switch (type) {
            case MESSAGE -> "MESSAGE";
            case CHAT -> "CHAT";
            case USER, ALL -> null;
        };

        var queryBuilder = NativeQuery.builder()
                .withQuery(q -> q.bool(b -> {
                    if (browseAll) {
                        applyChatScopeFilter(b, scopeChatIds, type);
                    } else {
                        b.should(s -> s.wildcard(w -> w
                                .field("content")
                                .value(wildcardValue(query))
                                .caseInsensitive(true)));
                        b.should(s -> s.wildcard(w -> w
                                .field("title")
                                .value(wildcardValue(query))
                                .caseInsensitive(true)));
                        b.minimumShouldMatch("1");
                        applyChatScopeFilter(b, scopeChatIds, type);
                    }
                    if (entityFilter != null) {
                        b.filter(f -> f.term(t -> t.field("entityType").value(entityFilter)));
                    }
                    return b;
                }))
                .withHighlightQuery(new HighlightQuery(
                        new Highlight(List.of(new HighlightField("content"), new HighlightField("title"))),
                        SearchDocument.class))
                .withMaxResults(200);

        var searchHits = elasticsearchOperations.search(queryBuilder.build(), SearchDocument.class);

        for (SearchHit<SearchDocument> hit : searchHits) {
            SearchDocument doc = hit.getContent();
            if ("USER".equals(doc.getEntityType())) {
                continue;
            }
            if (!isDocumentInScope(doc, scopeChatIds)) {
                continue;
            }
            String highlight = hit.getHighlightFields().values().stream()
                    .flatMap(List::stream)
                    .findFirst()
                    .orElse(doc.getContent() != null ? doc.getContent() : doc.getTitle());

            results.add(SearchResultItem.builder()
                    .entityType(doc.getEntityType())
                    .entityId(doc.getEntityId())
                    .title(doc.getTitle())
                    .content(highlight)
                    .chatId(doc.getChatId())
                    .userId(doc.getUserId())
                    .createdAt(doc.getCreatedAt())
                    .highlight(highlight)
                    .build());
        }

        return results;
    }

    private void applyChatScopeFilter(
            co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery.Builder b,
            Set<String> scopeChatIds,
            SearchEntityType type) {
        if (scopeChatIds.isEmpty()) {
            b.mustNot(mn -> mn.matchAll(ma -> ma));
            return;
        }
        List<FieldValue> chatIdValues = scopeChatIds.stream().map(FieldValue::of).toList();

        if (type == SearchEntityType.CHAT) {
            b.filter(f -> f.terms(t -> t.field("entityId").terms(ts -> ts.value(chatIdValues))));
        } else if (type == SearchEntityType.MESSAGE) {
            b.filter(f -> f.terms(t -> t.field("chatId").terms(ts -> ts.value(chatIdValues))));
        } else {
            b.filter(f -> f.bool(bb -> {
                bb.should(s -> s.bool(inner -> {
                    inner.filter(ff -> ff.term(t -> t.field("entityType").value("CHAT")));
                    inner.filter(ff -> ff.terms(t -> t.field("entityId").terms(ts -> ts.value(chatIdValues))));
                    return inner;
                }));
                bb.should(s -> s.bool(inner -> {
                    inner.filter(ff -> ff.term(t -> t.field("entityType").value("MESSAGE")));
                    inner.filter(ff -> ff.terms(t -> t.field("chatId").terms(ts -> ts.value(chatIdValues))));
                    return inner;
                }));
                bb.minimumShouldMatch("1");
                return bb;
            }));
        }
    }

    private boolean isDocumentInScope(SearchDocument doc, Set<String> scopeChatIds) {
        if ("CHAT".equals(doc.getEntityType())) {
            return scopeChatIds.contains(doc.getEntityId());
        }
        if ("MESSAGE".equals(doc.getEntityType())) {
            return doc.getChatId() != null && scopeChatIds.contains(doc.getChatId());
        }
        return false;
    }

    private SearchResultItem toMessageItem(Message m, String highlight) {
        return SearchResultItem.builder()
                .entityType("MESSAGE")
                .entityId(m.getId())
                .content(m.getContent())
                .chatId(m.getChatId())
                .userId(m.getSenderId())
                .createdAt(m.getCreatedAt())
                .highlight(highlight)
                .build();
    }

    private SearchResultItem toChatItem(Chat c, String highlight) {
        return SearchResultItem.builder()
                .entityType("CHAT")
                .entityId(c.getId())
                .title(c.getTitle())
                .content(c.getTitle())
                .createdAt(c.getCreatedAt())
                .highlight(highlight)
                .build();
    }

    private List<SearchResultItem> pageSlice(List<SearchResultItem> results, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.max(size, 1);
        int from = Math.min(safePage * safeSize, results.size());
        int to = Math.min(from + safeSize, results.size());
        return results.subList(from, to);
    }

    private int totalPages(int totalElements, int size) {
        int safeSize = Math.max(size, 1);
        return totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / safeSize);
    }

    private boolean isLastPage(int totalElements, int page, int size) {
        int pages = totalPages(totalElements, size);
        return pages == 0 || page >= pages - 1;
    }

    private String normalizeQuery(String query) {
        return query == null ? "" : query.trim();
    }

    private String wildcardValue(String query) {
        return "*" + query.replace("\\", "\\\\").replace("*", "\\*").replace("?", "\\?").toLowerCase() + "*";
    }
}
