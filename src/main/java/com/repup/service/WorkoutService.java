package com.repup.service;

import com.repup.domain.AppUser;
import com.repup.domain.Program;
import com.repup.domain.ProgramDay;
import com.repup.domain.ProgramExercise;
import com.repup.domain.TrainingExercise;
import com.repup.domain.WorkoutSession;
import com.repup.domain.WorkoutSet;
import com.repup.dto.DashboardView;
import com.repup.dto.SetRequest;
import com.repup.dto.WorkoutView;
import com.repup.repository.ProgramRepository;
import com.repup.repository.TrainingExerciseRepository;
import com.repup.repository.WorkoutSessionRepository;
import com.repup.repository.WorkoutSetRepository;
import com.repup.service.ProgressionService.SetResult;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Starting, logging and finishing workouts. Every lookup includes the user's id
 * (findByIdAndUserId), so a user can never read or change someone else's workout (FR-6).
 */
@Service
public class WorkoutService {

    private final WorkoutSessionRepository sessions;
    private final WorkoutSetRepository sets;
    private final ProgramRepository programs;
    private final TrainingExerciseRepository catalogue;
    private final ProgressionService progression;

    public WorkoutService(WorkoutSessionRepository sessions, WorkoutSetRepository sets, ProgramRepository programs,
                          TrainingExerciseRepository catalogue, ProgressionService progression) {
        this.sessions = sessions;
        this.sets = sets;
        this.programs = programs;
        this.catalogue = catalogue;
        this.progression = progression;
    }

    /** Starts a workout for a day of the user's active programme, or returns the unfinished one. */
    @Transactional
    public Long start(AppUser user, Long programDayId) {
        Optional<WorkoutSession> open = sessions.findFirstByUserIdAndFinishedAtIsNullOrderByStartedAtDesc(user.getId());
        if (open.isPresent()) {
            return open.get().getId(); // finish the current workout before starting another one
        }
        Program program = programs.findByUserIdAndActiveTrue(user.getId()).orElseThrow(NotFoundException::new);
        ProgramDay day = program.getDays().stream().filter(d -> d.getId().equals(programDayId))
                .findFirst().orElseThrow(NotFoundException::new);
        return sessions.save(new WorkoutSession(user, day)).getId();
    }

    /** Next day = the programme day after the last finished one (wrapping round), or day 1. */
    @Transactional(readOnly = true)
    public DashboardView dashboard(Long userId) {
        Optional<Program> program = programs.findByUserIdAndActiveTrue(userId);
        Optional<WorkoutSession> last = sessions.findByUserIdAndFinishedAtIsNotNullOrderByStartedAtDesc(
                userId, PageRequest.of(0, 1)).stream().findFirst();
        Long open = sessions.findFirstByUserIdAndFinishedAtIsNullOrderByStartedAtDesc(userId)
                .map(WorkoutSession::getId).orElse(null);

        ProgramDay next = program.map(p -> {
            List<ProgramDay> days = p.getDays();
            if (days.isEmpty()) return null;
            int lastIndex = last.map(WorkoutSession::getProgramDay)
                    .filter(d -> d != null && d.getProgram().getId().equals(p.getId()))
                    .map(days::indexOf).orElse(-1);
            return days.get((lastIndex + 1) % days.size());
        }).orElse(null);

        Instant weekStart = java.time.LocalDate.now(java.time.ZoneOffset.UTC)
                .with(java.time.DayOfWeek.MONDAY).atStartOfDay(java.time.ZoneOffset.UTC).toInstant();
        return new DashboardView(program.map(Program::getName).orElse(null),
                next == null ? null : next.getId(), next == null ? null : next.getName(), open,
                last.map(WorkoutSession::getId).orElse(null), last.map(WorkoutSession::getDayName).orElse(null),
                last.map(WorkoutSession::getStartedAt).orElse(null),
                sessions.countByUserIdAndFinishedAtIsNotNullAndStartedAtAfter(userId, weekStart));
    }

    @Transactional
    public Long saveSet(Long userId, Long sessionId, SetRequest request) {
        WorkoutSession session = openSession(userId, sessionId);
        Optional<WorkoutSet> existing = session.getSets().stream()
                .filter(s -> s.getExercise().getId().equals(request.trainingExerciseId())
                        && s.getSetNumber() == request.setNumber())
                .findFirst();
        if (existing.isPresent()) {
            existing.get().update(request.weightKg(), request.reps());
            return existing.get().getId();
        }
        TrainingExercise exercise = catalogue.findById(request.trainingExerciseId()).orElseThrow(NotFoundException::new);
        WorkoutSet set = sets.save(new WorkoutSet(session, exercise, request.setNumber(), request.weightKg(), request.reps()));
        session.getSets().add(set);
        return set.getId();
    }

    @Transactional
    public void updateSet(Long userId, Long setId, SetRequest request) {
        WorkoutSet set = ownSet(userId, setId);
        set.update(request.weightKg(), request.reps());
    }

    @Transactional
    public void deleteSet(Long userId, Long setId) {
        WorkoutSet set = ownSet(userId, setId);
        set.getSession().getSets().remove(set);
    }

    /** Finishes the workout. A workout without any sets is discarded instead. Returns false if discarded. */
    @Transactional
    public boolean finish(Long userId, Long sessionId, String notes) {
        WorkoutSession session = openSession(userId, sessionId);
        if (session.getSets().isEmpty()) {
            sessions.delete(session);
            return false;
        }
        String clean = notes == null || notes.isBlank() ? null : notes.strip();
        session.finish(clean != null && clean.length() > 1000 ? clean.substring(0, 1000) : clean);
        return true;
    }

    @Transactional(readOnly = true)
    public WorkoutView view(Long userId, Long sessionId) {
        WorkoutSession session = sessions.findByIdAndUserId(sessionId, userId).orElseThrow(NotFoundException::new);

        // Exercises in programme order, plus any logged exercise no longer in the programme.
        Map<Long, ProgramExercise> planned = new LinkedHashMap<>();
        if (session.getProgramDay() != null) {
            session.getProgramDay().getExercises().forEach(pe -> planned.put(pe.getExercise().getId(), pe));
        }
        Map<Long, TrainingExercise> exercises = new LinkedHashMap<>();
        planned.values().forEach(pe -> exercises.put(pe.getExercise().getId(), pe.getExercise()));
        session.getSets().forEach(s -> exercises.putIfAbsent(s.getExercise().getId(), s.getExercise()));

        List<WorkoutView.ExerciseBlock> blocks = new ArrayList<>();
        for (TrainingExercise te : exercises.values()) {
            ProgramExercise pe = planned.get(te.getId());
            int targetSets = pe == null ? 0 : pe.getSets();
            int repMin = pe == null ? 8 : pe.getRepMin();
            int repMax = pe == null ? 12 : pe.getRepMax();
            int rest = pe == null ? 90 : pe.getRestSeconds();

            List<List<SetResult>> history = history(userId, te.getId(), session.getId());
            ProgressionService.Suggestion suggestion = progression.suggest(
                    new ProgressionService.Target(Math.max(targetSets, 1), repMin, repMax, te.getLoadIncrementKg()), history);
            List<SetResult> previous = history.isEmpty() ? List.of() : history.get(0);

            List<WorkoutSet> logged = session.getSets().stream()
                    .filter(s -> s.getExercise().getId().equals(te.getId()))
                    .sorted(Comparator.comparingInt(WorkoutSet::getSetNumber)).toList();
            int rowCount = Math.max(targetSets, logged.stream().mapToInt(WorkoutSet::getSetNumber).max().orElse(0));
            List<WorkoutView.Row> rows = new ArrayList<>();
            for (int n = 1; n <= rowCount; n++) {
                int number = n;
                Optional<WorkoutSet> saved = logged.stream().filter(s -> s.getSetNumber() == number).findFirst();
                String prev = previous.size() >= n ? previous.get(n - 1).weightKg().stripTrailingZeros().toPlainString()
                        + " × " + previous.get(n - 1).reps() : "–"; // the kg column header gives the unit
                rows.add(saved.map(s -> new WorkoutView.Row(number, prev, s.getWeightKg(), s.getReps(), s.getId()))
                        .orElse(new WorkoutView.Row(number, prev, suggestion.weightKg(), suggestion.reps(), null)));
            }
            blocks.add(new WorkoutView.ExerciseBlock(te.getId(), pe == null ? null : pe.getId(), te.getName(),
                    te.getLibraryExercise() == null ? null : te.getLibraryExercise().getSlug(),
                    targetSets, repMin, repMax, rest, suggestion.message(), rows));
        }

        WorkoutView.Summary summary = session.isFinished() ? summary(userId, session) : null;
        return new WorkoutView(session.getId(), session.getDayName(), session.getStartedAt(), session.getFinishedAt(),
                session.getNotes(), blocks, summary);
    }

    /** Earlier finished sessions with this exercise, newest first, each as its list of sets (max 3 sessions). */
    private List<List<SetResult>> history(Long userId, Long exerciseId, Long excludeSessionId) {
        return sessions.findRecentWithExercise(userId, exerciseId, excludeSessionId, PageRequest.of(0, 3)).stream()
                .map(s -> s.getSets().stream().filter(ws -> ws.getExercise().getId().equals(exerciseId))
                        .sorted(Comparator.comparingInt(WorkoutSet::getSetNumber))
                        .map(ws -> new SetResult(ws.getWeightKg(), ws.getReps())).toList())
                .toList();
    }

    /** Duration, total volume (kg × reps) and new estimated-1RM records. */
    private WorkoutView.Summary summary(Long userId, WorkoutSession session) {
        BigDecimal volume = session.getSets().stream()
                .map(s -> s.getWeightKg().multiply(BigDecimal.valueOf(s.getReps())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        List<String> records = new ArrayList<>();
        Map<TrainingExercise, List<WorkoutSet>> byExercise = new LinkedHashMap<>();
        session.getSets().forEach(s -> byExercise.computeIfAbsent(s.getExercise(), k -> new ArrayList<>()).add(s));
        byExercise.forEach((exercise, list) -> {
            BigDecimal best = bestE1rm(list);
            if (best == null) return;
            BigDecimal before = bestE1rm(sets.findFinishedByUserAndExercise(userId, exercise.getId()).stream()
                    .filter(s -> s.getSession().getStartedAt().isBefore(session.getStartedAt())).toList());
            if (before != null && best.compareTo(before) > 0) { // first time is not a "record"
                records.add(exercise.getName() + ": new best estimated 1RM " + ProgressionService.kg(best));
            }
        });
        long minutes = Duration.between(session.getStartedAt(),
                session.getFinishedAt() == null ? Instant.now() : session.getFinishedAt()).toMinutes();
        return new WorkoutView.Summary(minutes, volume.stripTrailingZeros(), session.getSets().size(), records);
    }

    private static BigDecimal bestE1rm(List<WorkoutSet> list) {
        return list.stream().map(s -> ProgressionService.estimatedOneRepMax(s.getWeightKg(), s.getReps()))
                .filter(java.util.Objects::nonNull).max(BigDecimal::compareTo).orElse(null);
    }

    private WorkoutSession openSession(Long userId, Long sessionId) {
        WorkoutSession session = sessions.findByIdAndUserId(sessionId, userId).orElseThrow(NotFoundException::new);
        if (session.isFinished()) {
            throw new IllegalStateException("This workout is already finished");
        }
        return session;
    }

    private WorkoutSet ownSet(Long userId, Long setId) {
        WorkoutSet set = sets.findByIdAndSessionUserId(setId, userId).orElseThrow(NotFoundException::new);
        if (set.getSession().isFinished()) {
            throw new IllegalStateException("This workout is already finished");
        }
        return set;
    }
}
