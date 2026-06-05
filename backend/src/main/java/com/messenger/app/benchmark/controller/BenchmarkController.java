package com.messenger.app.benchmark.controller;

import com.messenger.app.common.enums.SearchEngine;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import com.messenger.app.benchmark.dto.BenchmarkSummary;
import com.messenger.app.benchmark.dto.EngineStats;
import com.messenger.app.benchmark.dto.SeedResult;
import com.messenger.app.benchmark.model.SearchBenchmark;
import com.messenger.app.benchmark.model.SearchComparisonRun;
import com.messenger.app.benchmark.repository.SearchBenchmarkRepository;
import com.messenger.app.benchmark.repository.SearchComparisonRunRepository;
import com.messenger.app.benchmark.service.BenchmarkSeedService;
import com.messenger.app.common.dto.PageResponse;

@RestController
@RequestMapping("/api/benchmarks")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class BenchmarkController {

    private final SearchBenchmarkRepository benchmarkRepository;
    private final SearchComparisonRunRepository comparisonRunRepository;
    private final BenchmarkSeedService seedService;

    @GetMapping
    public ResponseEntity<PageResponse<SearchBenchmark>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return ResponseEntity.ok(PageResponse.from(
                benchmarkRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size))));
    }

    @GetMapping("/summary")
    public ResponseEntity<BenchmarkSummary> summary() {
        List<SearchBenchmark> all = benchmarkRepository.findTop100ByOrderByCreatedAtDesc();

        Map<SearchEngine, List<Long>> byEngine = all.stream()
                .filter(b -> Boolean.TRUE.equals(b.getSuccess()))
                .collect(Collectors.groupingBy(
                        SearchBenchmark::getSearchEngine,
                        Collectors.mapping(SearchBenchmark::getDurationMs, Collectors.toList())));

        Map<SearchEngine, EngineStats> stats = new EnumMap<>(SearchEngine.class);
        for (SearchEngine engine : SearchEngine.values()) {
            List<Long> durations = byEngine.getOrDefault(engine, List.of());
            stats.put(engine, computeStats(durations));
        }

        List<SearchComparisonRun> comparisons = comparisonRunRepository.findTop50ByOrderByCreatedAtDesc();

        return ResponseEntity.ok(BenchmarkSummary.builder()
                .engineStats(stats)
                .recentComparisons(comparisons)
                .totalBenchmarks(all.size())
                .build());
    }

    @GetMapping(value = "/export.csv", produces = "text/csv")
    public ResponseEntity<String> exportCsv() {
        List<SearchBenchmark> benchmarks = benchmarkRepository.findAll();
        StringBuilder csv = new StringBuilder();
        csv.append("id,userId,queryText,searchEngine,entityType,resultCount,durationMs,datasetSize,createdAt,success,errorMessage\n");

        DateTimeFormatter fmt = DateTimeFormatter.ISO_INSTANT;
        for (SearchBenchmark b : benchmarks) {
            csv.append(String.format("%d,%s,\"%s\",%s,%s,%d,%d,%d,%s,%s,\"%s\"\n",
                    b.getId(),
                    b.getUserId(),
                    escape(b.getQueryText()),
                    b.getSearchEngine(),
                    b.getEntityType(),
                    b.getResultCount(),
                    b.getDurationMs(),
                    b.getDatasetSize(),
                    b.getCreatedAt() != null ? fmt.format(b.getCreatedAt()) : "",
                    b.getSuccess(),
                    escape(b.getErrorMessage())));
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=benchmarks.csv")
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(csv.toString());
    }

    @PostMapping("/seed")
    public ResponseEntity<SeedResult> seed(
            @RequestParam(defaultValue = "10") int users,
            @RequestParam(defaultValue = "50") int chats,
            @RequestParam(defaultValue = "100") int messagesPerChat) {
        return ResponseEntity.ok(seedService.seed(users, chats, messagesPerChat));
    }

    @DeleteMapping("/seed")
    public ResponseEntity<SeedResult> clearSeedData() {
        return ResponseEntity.ok(seedService.clearSeedData());
    }

    private EngineStats computeStats(List<Long> durations) {
        if (durations.isEmpty()) {
            return EngineStats.builder().count(0).avgMs(0).p50Ms(0).p95Ms(0).build();
        }
        List<Long> sorted = durations.stream().sorted().toList();
        double avg = sorted.stream().mapToLong(Long::longValue).average().orElse(0);
        long p50 = percentile(sorted, 50);
        long p95 = percentile(sorted, 95);
        return EngineStats.builder()
                .count(sorted.size())
                .avgMs(avg)
                .p50Ms(p50)
                .p95Ms(p95)
                .build();
    }

    private long percentile(List<Long> sorted, int p) {
        if (sorted.isEmpty()) return 0;
        int index = (int) Math.ceil(p / 100.0 * sorted.size()) - 1;
        return sorted.get(Math.max(0, Math.min(index, sorted.size() - 1)));
    }

    private String escape(String s) {
        if (s == null) return "";
        return s.replace("\"", "\"\"");
    }
}
