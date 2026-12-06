package com.repup.domain;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * The 13 muscle groups drawn on the body diagram (templates/fragments/musclemap.html).
 * {@code wgerIds} maps the muscles of the wger API (https://wger.de/api/v2/muscle/) onto our groups,
 * so library exercises can be drawn too.
 */
public enum MuscleGroup {
    CHEST("Chest", 4),
    SHOULDERS("Shoulders", 2),
    TRAPS("Traps", 9),
    BICEPS("Biceps", 1, 13),
    TRICEPS("Triceps", 5),
    ABS("Abs", 6),
    OBLIQUES("Obliques", 14, 3),
    LATS("Lats", 12),
    LOWER_BACK("Lower back"),
    GLUTES("Glutes", 8),
    QUADS("Quads", 10),
    HAMSTRINGS("Hamstrings", 11),
    CALVES("Calves", 7, 15);

    private final String label;
    private final int[] wgerIds;

    MuscleGroup(String label, int... wgerIds) {
        this.label = label;
        this.wgerIds = wgerIds;
    }

    public String getLabel() { return label; }

    public static Optional<MuscleGroup> fromWgerId(int wgerId) {
        return Arrays.stream(values()).filter(g -> Arrays.stream(g.wgerIds).anyMatch(id -> id == wgerId)).findFirst();
    }

    /** Parses the comma-separated codes stored in training_exercise (e.g. "QUADS,GLUTES"). */
    public static List<MuscleGroup> parseList(String codes) {
        if (codes == null || codes.isBlank()) return List.of();
        return Arrays.stream(codes.split(",")).map(String::strip).map(MuscleGroup::valueOf).toList();
    }
}
