package com.messenger.app.search.repository;

import com.messenger.app.search.model.SearchDocument;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

public interface SearchDocumentRepository extends ElasticsearchRepository<SearchDocument, String> {
}
