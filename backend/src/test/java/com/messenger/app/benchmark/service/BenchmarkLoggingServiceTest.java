package com.messenger.app.benchmark.service;

import com.messenger.app.benchmark.model.SearchBenchmark;
import com.messenger.app.benchmark.model.SearchComparisonRun;
import com.messenger.app.benchmark.repository.SearchBenchmarkRepository;
import com.messenger.app.benchmark.repository.SearchComparisonRunRepository;
import com.messenger.app.common.enums.SearchEngine;
import com.messenger.app.common.enums.SearchEntityType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BenchmarkLoggingServiceTest {

    @Mock
    private SearchBenchmarkRepository benchmarkRepository;
    @Mock
    private SearchComparisonRunRepository comparisonRunRepository;

    @InjectMocks
    private BenchmarkLoggingService benchmarkLoggingService;

    @Test
    void logBenchmark_savesEntity() {
        benchmarkLoggingService.logBenchmark(
                "user-1", "query", SearchEngine.MONGODB, SearchEntityType.MESSAGE,
                5, 42L, 1000L, true, null);

        ArgumentCaptor<SearchBenchmark> captor = ArgumentCaptor.forClass(SearchBenchmark.class);
        verify(benchmarkRepository).save(captor.capture());

        SearchBenchmark saved = captor.getValue();
        assertEquals("user-1", saved.getUserId());
        assertEquals("query", saved.getQueryText());
        assertEquals(SearchEngine.MONGODB, saved.getSearchEngine());
        assertEquals(5, saved.getResultCount());
        assertEquals(42L, saved.getDurationMs());
        assertTrue(saved.getSuccess());
    }

    @Test
    void logComparison_savesRun() {
        benchmarkLoggingService.logComparison(
                "user-1", "test", 100L, 50L, 10, 12, SearchEngine.ELASTICSEARCH);

        ArgumentCaptor<SearchComparisonRun> captor = ArgumentCaptor.forClass(SearchComparisonRun.class);
        verify(comparisonRunRepository).save(captor.capture());

        SearchComparisonRun run = captor.getValue();
        assertEquals(100L, run.getMongoDurationMs());
        assertEquals(50L, run.getElasticDurationMs());
        assertEquals(SearchEngine.ELASTICSEARCH, run.getFasterEngine());
    }
}
