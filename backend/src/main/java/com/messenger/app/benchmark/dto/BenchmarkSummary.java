package com.messenger.app.benchmark.dto;

import com.messenger.app.benchmark.model.SearchComparisonRun;
import com.messenger.app.common.enums.SearchEngine;
import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@Builder
public class BenchmarkSummary {
    private Map<SearchEngine, EngineStats> engineStats;
    private List<SearchComparisonRun> recentComparisons;
    private int totalBenchmarks;
}
