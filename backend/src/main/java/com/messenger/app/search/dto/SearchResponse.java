package com.messenger.app.search.dto;

import com.messenger.app.common.enums.SearchEngine;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
public class SearchResponse {
    private SearchEngine engine;
    private String query;
    private long durationMs;
    private int resultCount;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;
    private boolean first;
    private boolean last;
    private List<SearchResultItem> results;
}
