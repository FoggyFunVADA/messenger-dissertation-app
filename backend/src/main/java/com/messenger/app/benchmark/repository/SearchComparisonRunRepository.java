package com.messenger.app.benchmark.repository;

import com.messenger.app.benchmark.model.SearchComparisonRun;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SearchComparisonRunRepository extends JpaRepository<SearchComparisonRun, Long> {
    List<SearchComparisonRun> findTop50ByOrderByCreatedAtDesc();
}
