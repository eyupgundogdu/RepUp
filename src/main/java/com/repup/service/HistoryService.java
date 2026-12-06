package com.repup.service;

import com.repup.domain.TrainingExercise;
import com.repup.domain.WorkoutSet;
import com.repup.dto.HistoryItem;
import com.repup.dto.ProgressView;
import com.repup.repository.TrainingExerciseRepository;
import com.repup.repository.WorkoutSessionRepository;
import com.repup.repository.WorkoutSetRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Workout history and per-exercise progress. All queries are filtered by the user's id (FR-6). */
@Service
@Transactional(readOnly = true)
public class HistoryService {

    public static final int PAGE_SIZE = 20;

    private final WorkoutSessionRepository sessions;
    private final WorkoutSetRepository sets;
    private final TrainingExerciseRepository catalogue;

    public HistoryService(WorkoutSessionRepository sessions, WorkoutSetRepository sets,
                          TrainingExerciseRepository catalogue) {
        this.sessions = sessions;
        this.sets = sets;
        this.catalogue = catalogue;
    }

    public Page<HistoryItem> history(Long userId, int page) {
        return sessions.findByUserIdAndFinishedAtIsNotNull(userId,
                        PageRequest.of(Math.max(page, 0), PAGE_SIZE, Sort.by(Sort.Direction.DESC, "startedAt")))
                .map(s -> new HistoryItem(s.getId(), s.getDayName(), s.getStartedAt(),
                        Duration.between(s.getStartedAt(), s.getFinishedAt()).toMinutes(), s.getSets().size(),
                        volume(s.getSets())));
    }

    public List<ProgressView.Summary> exercisesWithProgress(Long userId) {
        List<ProgressView.Summary> list = new ArrayList<>();
        for (TrainingExercise te : sets.findLoggedExercises(userId)) {
            List<WorkoutSet> all = sets.findFinishedByUserAndExercise(userId, te.getId());
            long sessionCount = all.stream().map(s -> s.getSession().getId()).distinct().count();
            BigDecimal heaviest = all.stream().map(WorkoutSet::getWeightKg).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
            list.add(new ProgressView.Summary(te.getSlug(), te.getName(), (int) sessionCount, heaviest.stripTrailingZeros()));
        }
        list.sort(Comparator.comparing(ProgressView.Summary::name));
        return list;
    }

    /**
     * FR-3: on a public exercise page, a logged-in user sees their own best set, if the library
     * exercise is linked to a catalogue exercise they have logged. Returns e.g. "100 kg × 5".
     */
    public java.util.Optional<String> personalBest(Long userId, String librarySlug) {
        return catalogue.findByLibraryExerciseSlug(librarySlug).stream()
                .flatMap(te -> sets.findFinishedByUserAndExercise(userId, te.getId()).stream())
                .max(Comparator.comparing(WorkoutSet::getWeightKg).thenComparingInt(WorkoutSet::getReps))
                .map(s -> ProgressionService.kg(s.getWeightKg()) + " × " + s.getReps());
    }

    public ProgressView progress(Long userId, String slug) {
        TrainingExercise te = catalogue.findBySlug(slug).orElseThrow(NotFoundException::new);
        List<WorkoutSet> all = sets.findFinishedByUserAndExercise(userId, te.getId());

        Map<Long, List<WorkoutSet>> bySession = new LinkedHashMap<>();
        all.forEach(s -> bySession.computeIfAbsent(s.getSession().getId(), k -> new ArrayList<>()).add(s));

        List<ProgressView.Point> points = new ArrayList<>();
        for (List<WorkoutSet> day : bySession.values()) {
            LocalDate date = LocalDate.ofInstant(day.get(0).getSession().getStartedAt(), ZoneOffset.UTC);
            BigDecimal top = day.stream().map(WorkoutSet::getWeightKg).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
            BigDecimal e1rm = day.stream().map(s -> ProgressionService.estimatedOneRepMax(s.getWeightKg(), s.getReps()))
                    .filter(Objects::nonNull).max(BigDecimal::compareTo).orElse(null);
            points.add(new ProgressView.Point(date, top.stripTrailingZeros(), e1rm, volume(day)));
        }

        ProgressView.Records records = null;
        if (!points.isEmpty()) {
            ProgressView.Point bestVolume = points.stream().max(Comparator.comparing(ProgressView.Point::volumeKg)).get();
            records = new ProgressView.Records(
                    points.stream().map(ProgressView.Point::topWeightKg).max(BigDecimal::compareTo).get(),
                    points.stream().map(ProgressView.Point::e1rmKg).filter(Objects::nonNull).max(BigDecimal::compareTo).orElse(null),
                    bestVolume.volumeKg(), bestVolume.date());
        }
        return new ProgressView(te.getSlug(), te.getName(), points, records);
    }

    private static BigDecimal volume(List<WorkoutSet> list) {
        return list.stream().map(s -> s.getWeightKg().multiply(BigDecimal.valueOf(s.getReps())))
                .reduce(BigDecimal.ZERO, BigDecimal::add).stripTrailingZeros();
    }
}
