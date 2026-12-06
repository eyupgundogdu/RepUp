package com.repup.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Progress page for one exercise (FR-15): chart points plus personal records. */
public record ProgressView(String slug, String name, List<Point> points, Records records) {

    /** One finished workout: heaviest set weight and best estimated 1RM that day. e1rm may be null. */
    public record Point(LocalDate date, BigDecimal topWeightKg, BigDecimal e1rmKg, BigDecimal volumeKg) {
    }

    public record Records(BigDecimal heaviestKg, BigDecimal bestE1rmKg, BigDecimal bestVolumeKg, LocalDate bestVolumeDate) {
    }

    /** Overview row on /app/progress. */
    public record Summary(String slug, String name, int sessions, BigDecimal heaviestKg) {
    }
}
