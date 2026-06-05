package com.messenger.app.benchmark.dto;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class EngineStats {
    private int count;
    private double avgMs;
    private long p50Ms;
    private long p95Ms;
}
