package com.repup.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** One row of the workout history list (FR-14). */
public record HistoryItem(Long id, String dayName, Instant startedAt, long durationMinutes, int setCount,
                          BigDecimal volumeKg) {
}
