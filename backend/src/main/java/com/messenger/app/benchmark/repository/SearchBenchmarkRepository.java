package com.messenger.app.benchmark.repository;

import com.messenger.app.benchmark.model.SearchBenchmark;
import com.messenger.app.common.enums.SearchEngine;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface SearchBenchmarkRepository extends JpaRepository<SearchBenchmark, Long> {
    Page<SearchBenchmark> findAllByOrderByCreatedAtDesc(Pageable pageable);

    @Query("SELECT AVG(b.durationMs) FROM SearchBenchmark b WHERE b.searchEngine = :engine")
    Double averageDurationByEngine(SearchEngine engine);

    List<SearchBenchmark> findTop100ByOrderByCreatedAtDesc();
}
