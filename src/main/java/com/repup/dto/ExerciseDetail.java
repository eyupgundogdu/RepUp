package com.repup.dto;

import java.util.List;

/** Everything the exercise detail page shows. descriptionHtml is already jsoup-sanitised. */
public record ExerciseDetail(String slug, String name, String descriptionHtml, String imageUrl, String category,
                             List<String> primaryMuscles, List<String> secondaryMuscles, List<String> equipment,
                             List<ExerciseCard> similar, MuscleMapView muscleMap) {

    public ExerciseDetail(String slug, String name, String descriptionHtml, String imageUrl, String category,
                          List<String> primaryMuscles, List<String> secondaryMuscles, List<String> equipment,
                          List<ExerciseCard> similar) {
        this(slug, name, descriptionHtml, imageUrl, category, primaryMuscles, secondaryMuscles, equipment, similar, null);
    }
}
