package com.messenger.app.benchmark.model;

import com.messenger.app.common.enums.SearchEngine;
import com.messenger.app.common.enums.SearchEntityType;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "search_benchmarks")
public class SearchBenchmark {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String userId;

    private String queryText;

    @Enumerated(EnumType.STRING)
    private SearchEngine searchEngine;

    @Enumerated(EnumType.STRING)
    private SearchEntityType entityType;

    private Integer resultCount;

    private Long durationMs;

    private Long datasetSize;

    private Instant createdAt;

    private String requestId;

    private Boolean success;

    @Column(length = 2000)
    private String errorMessage;
}
