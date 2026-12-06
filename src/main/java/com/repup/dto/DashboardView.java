package com.repup.dto;

import java.time.Instant;

/** Dashboard data (FR-10). Any part can be null, e.g. before the first workout. */
public record DashboardView(String programName, Long nextDayId, String nextDayName, Long openWorkoutId,
                            Long lastWorkoutId, String lastWorkoutName, Instant lastWorkoutDate,
                            long workoutsThisWeek) {
}
