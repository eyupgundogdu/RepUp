package com.repup.repository;

import com.repup.domain.TrainingExercise;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TrainingExerciseRepository extends JpaRepository<TrainingExercise, Long> {
    List<TrainingExercise> findAllByOrderBySortOrderAsc();
    List<TrainingExercise> findByLibraryExerciseIsNull();
    java.util.Optional<TrainingExercise> findBySlug(String slug);
    List<TrainingExercise> findByLibraryExerciseSlug(String librarySlug);
}
