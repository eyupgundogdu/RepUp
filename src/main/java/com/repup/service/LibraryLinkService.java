package com.repup.service;

import com.repup.domain.TrainingExercise;
import com.repup.repository.ExerciseRepository;
import com.repup.repository.TrainingExerciseRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Connects catalogue exercises (used by programmes) to wger library pages by trying each
 * candidate name from {@code wger_names}. Unlinked exercises still work in programmes;
 * they just have no "how to" link.
 */
@Service
public class LibraryLinkService {

    private static final Logger log = LoggerFactory.getLogger(LibraryLinkService.class);

    private final TrainingExerciseRepository catalogue;
    private final ExerciseRepository exercises;

    public LibraryLinkService(TrainingExerciseRepository catalogue, ExerciseRepository exercises) {
        this.catalogue = catalogue;
        this.exercises = exercises;
    }

    @Transactional
    public int linkUnmatched() {
        int linked = 0;
        for (TrainingExercise te : catalogue.findByLibraryExerciseIsNull()) {
            for (String candidate : te.getWgerNameCandidates()) {
                var match = exercises.findFirstByNameIgnoreCaseOrderByIdAsc(candidate);
                if (match.isPresent()) {
                    te.linkLibraryExercise(match.get());
                    linked++;
                    break;
                }
            }
        }
        log.info("Linked {} catalogue exercises to the wger library", linked);
        return linked;
    }
}
