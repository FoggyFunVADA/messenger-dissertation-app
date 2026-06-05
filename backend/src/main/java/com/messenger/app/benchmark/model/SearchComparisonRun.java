package com.messenger.app.benchmark.model;

import com.messenger.app.common.enums.SearchEngine;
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
@Table(name = "search_comparison_runs")
public class SearchComparisonRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String userId;

    private String queryText;

    private Long mongoDurationMs;

    private Long elasticDurationMs;

    private Integer mongoResultCount;

    private Integer elasticResultCount;

    @Enumerated(EnumType.STRING)
    private SearchEngine fasterEngine;

    private Instant createdAt;
}
