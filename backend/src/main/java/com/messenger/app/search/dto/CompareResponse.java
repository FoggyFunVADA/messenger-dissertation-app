package com.messenger.app.search.dto;

import com.messenger.app.common.enums.SearchEngine;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CompareResponse {
    private String query;
    private SearchResponse mongo;
    private SearchResponse elasticsearch;
    private SearchEngine fasterEngine;
}
