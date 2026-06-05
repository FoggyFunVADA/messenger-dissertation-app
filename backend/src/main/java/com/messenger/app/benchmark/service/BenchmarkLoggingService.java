package com.messenger.app.benchmark.service;

import com.messenger.app.benchmark.model.SearchBenchmark;
import com.messenger.app.benchmark.model.SearchComparisonRun;
import com.messenger.app.benchmark.repository.SearchBenchmarkRepository;
import com.messenger.app.benchmark.repository.SearchComparisonRunRepository;
import com.messenger.app.common.enums.SearchEngine;
import com.messenger.app.common.enums.SearchEntityType;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class BenchmarkLoggingService {

    private static final Logger searchLog = LoggerFactory.getLogger("com.messenger.app.search");

    private final SearchBenchmarkRepository benchmarkRepository;
    private final SearchComparisonRunRepository comparisonRunRepository;

    public void logBenchmark(String userId, String query, SearchEngine engine, SearchEntityType type,
                             int resultCount, long durationMs, long datasetSize,
                             boolean success, String errorMessage) {
        String requestId = UUID.randomUUID().toString();

        SearchBenchmark benchmark = SearchBenchmark.builder()
                .userId(userId)
                .queryText(query)
                .searchEngine(engine)
                .entityType(type)
                .resultCount(resultCount)
                .durationMs(durationMs)
                .datasetSize(datasetSize)
                .createdAt(Instant.now())
                .requestId(requestId)
                .success(success)
                .errorMessage(errorMessage)
                .build();

        benchmarkRepository.save(benchmark);

        searchLog.info("BENCHMARK engine={} query='{}' type={} durationMs={} results={} datasetSize={} success={}",
                engine, query, type, durationMs, resultCount, datasetSize, success);
    }

    public void logComparison(String userId, String query,
                              long mongoDuration, long elasticDuration,
                              int mongoResults, int elasticResults,
                              SearchEngine fasterEngine) {
        SearchComparisonRun run = SearchComparisonRun.builder()
                .userId(userId)
                .queryText(query)
                .mongoDurationMs(mongoDuration)
                .elasticDurationMs(elasticDuration)
                .mongoResultCount(mongoResults)
                .elasticResultCount(elasticResults)
                .fasterEngine(fasterEngine)
                .createdAt(Instant.now())
                .build();

        comparisonRunRepository.save(run);

        searchLog.info("COMPARE query='{}' mongoMs={} elasticMs={} faster={}",
                query, mongoDuration, elasticDuration, fasterEngine);
    }
}
