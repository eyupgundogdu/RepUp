package com.repup.service;

import com.repup.domain.Program;
import com.repup.domain.WorkoutSet;
import com.repup.dto.MuscleMapView;
import com.repup.repository.ProgramRepository;
import com.repup.repository.WorkoutSetRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;

/**
 * Builds the muscle heatmaps: what a programme plans per week, and what the user really did this week.
 * Like every service, it only reads the logged-in user's own rows.
 */
@Service
public class MuscleMapService {

    private final ProgramRepository programs;
    private final WorkoutSetRepository sets;

    public MuscleMapService(ProgramRepository programs, WorkoutSetRepository sets) {
        this.programs = programs;
        this.sets = sets;
    }

    /** Planned weekly sets of the active programme (each programme day is done once a week). */
    @Transactional(readOnly = true)
    public Optional<MuscleMapView> plannedForActiveProgram(Long userId) {
        return programs.findByUserIdAndActiveTrue(userId).map(MuscleMapService::planned);
    }

    public static MuscleMapView planned(Program program) {
        MuscleLoad load = new MuscleLoad();
        program.getDays().forEach(d -> d.getExercises().forEach(pe ->
                load.add(pe.getExercise().getPrimaryMuscles(), pe.getExercise().getSecondaryMuscles(), pe.getSets())));
        return load.toView();
    }

    /** Sets logged since Monday 00:00 (UTC), counted per muscle. */
    @Transactional(readOnly = true)
    public MuscleMapView thisWeek(Long userId) {
        Instant monday = LocalDate.now(ZoneOffset.UTC).with(DayOfWeek.MONDAY).atStartOfDay(ZoneOffset.UTC).toInstant();
        MuscleLoad load = new MuscleLoad();
        for (WorkoutSet s : sets.findByUserSince(userId, monday)) {
            load.add(s.getExercise().getPrimaryMuscles(), s.getExercise().getSecondaryMuscles(), 1);
        }
        return load.toView();
    }
}
