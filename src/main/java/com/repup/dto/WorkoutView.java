package com.repup.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Everything the live workout screen and the finished-workout summary show. */
public record WorkoutView(Long id, String dayName, Instant startedAt, Instant finishedAt, String notes,
                          List<ExerciseBlock> exercises, Summary summary) {

    public boolean finished() {
        return finishedAt != null;
    }

    public record ExerciseBlock(Long trainingExerciseId, Long programExerciseId, String name, String librarySlug, int targetSets,
                                int repMin, int repMax, int restSeconds, String suggestion, List<Row> rows) {
    }

    /** One row of the Set | Previous | kg | Reps | ✓ table. setId is null until the set is saved. */
    public record Row(int setNumber, String previous, BigDecimal weightKg, Integer reps, Long setId) {

        public boolean done() {
            return setId != null;
        }
    }

    public record Summary(long durationMinutes, BigDecimal totalVolumeKg, int setCount, List<String> records) {
    }
}
