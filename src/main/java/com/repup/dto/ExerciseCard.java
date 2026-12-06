package com.repup.dto;

import java.util.List;

/** What the library list and "similar exercises" need to show one exercise. */
public record ExerciseCard(String slug, String name, String imageUrl, String category, List<String> primaryMuscles) {
}
