package com.repup.service.wger;

import java.util.List;

/**
 * One exercise as read from the wger API, already cleaned up (English name, sanitised description).
 * Plain data with no database code, so the parser can be unit-tested on its own.
 */
public record WgerExerciseData(
        int wgerId,
        String name,
        String descriptionHtml,
        Ref category,
        List<MuscleData> muscles,
        List<Ref> equipment,
        String imageUrl) {

    /** A wger object we only need the id and name of (category, equipment). */
    public record Ref(int wgerId, String name) {
    }

    public record MuscleData(int wgerId, String name, boolean front, boolean primary) {
    }
}
