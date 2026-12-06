package com.repup.service;

import com.repup.domain.AppUser;
import com.repup.domain.Goal;
import com.repup.domain.Level;
import com.repup.domain.MuscleGroup;
import com.repup.domain.Program;
import com.repup.domain.ProgramDay;
import com.repup.domain.ProgramExercise;
import com.repup.domain.TrainingExercise;
import com.repup.domain.UserProfile;
import com.repup.dto.ExerciseTargetForm;
import com.repup.dto.ProgramEditorView;
import com.repup.repository.ProgramRepository;
import com.repup.repository.TrainingExerciseRepository;
import com.repup.repository.UserProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Custom programmes: the user builds (or edits) a programme day by day, choosing exercises from
 * our catalogue. A new custom programme is a draft until the user switches to it; then the old
 * active programme is archived like after onboarding, so history keeps working.
 *
 * <p>Every method loads the programme with the user's id (findByIdAndUserId), so another user's
 * programme gives 404 (FR-6). Archived programmes can't be edited.
 */
@Service
public class CustomProgramService {

    private final ProgramRepository programs;
    private final TrainingExerciseRepository catalogue;
    private final UserProfileRepository profiles;

    public CustomProgramService(ProgramRepository programs, TrainingExerciseRepository catalogue,
                                UserProfileRepository profiles) {
        this.programs = programs;
        this.catalogue = catalogue;
        this.profiles = profiles;
    }

    /** Returns the user's unfinished draft, or starts a new one with one empty day. */
    @Transactional
    public Long createDraft(AppUser user) {
        return programs.findFirstByUserIdAndActiveFalseAndArchivedAtIsNull(user.getId())
                .orElseGet(() -> {
                    UserProfile profile = profiles.findByUserId(user.getId()).orElse(null);
                    Goal goal = profile != null && profile.getGoal() != null ? profile.getGoal() : Goal.MUSCLE;
                    Level level = profile != null && profile.getLevel() != null ? profile.getLevel() : Level.BEGINNER;
                    return programs.save(Program.customDraft(user, goal, level));
                }).getId();
    }

    @Transactional(readOnly = true)
    public java.util.Optional<Long> draftId(Long userId) {
        return programs.findFirstByUserIdAndActiveFalseAndArchivedAtIsNull(userId).map(Program::getId);
    }

    @Transactional(readOnly = true)
    public ProgramEditorView editor(Long userId, Long programId) {
        Program p = editable(userId, programId);
        List<ProgramEditorView.Day> days = p.getDays().stream().map(d -> new ProgramEditorView.Day(d.getId(), d.getName(),
                d.getExercises().stream().map(pe -> new ProgramEditorView.Item(pe.getId(), pe.getExercise().getName(),
                        pe.getExercise().getPrimaryMuscles().stream().map(MuscleGroup::getLabel).collect(Collectors.joining(", ")),
                        pe.getSets(), pe.getRepMin(), pe.getRepMax(), pe.getRestSeconds())).toList())).toList();
        return new ProgramEditorView(p.getId(), p.getName(), p.isActive(), days, exerciseOptions(),
                MuscleMapService.planned(p));
    }

    @Transactional
    public void rename(Long userId, Long programId, String name) {
        editable(userId, programId).rename(clean(name, 100, "My programme"));
    }

    @Transactional
    public Long addDay(Long userId, Long programId) {
        Program p = editable(userId, programId);
        if (p.getDays().size() >= 7) {
            throw new IllegalStateException("A programme can have at most 7 days");
        }
        p.addDayAtEnd("Day " + (p.getDays().size() + 1));
        programs.saveAndFlush(p);
        return p.getDays().get(p.getDays().size() - 1).getId();
    }

    @Transactional
    public void renameDay(Long userId, Long programId, Long dayId, String name) {
        day(editable(userId, programId), dayId).rename(clean(name, 50, "Day"));
    }

    @Transactional
    public void removeDay(Long userId, Long programId, Long dayId) {
        Program p = editable(userId, programId);
        p.removeDay(day(p, dayId));
    }

    @Transactional
    public void addExercise(Long userId, Long programId, Long dayId, ExerciseTargetForm form) {
        ProgramDay day = day(editable(userId, programId), dayId);
        TrainingExercise exercise = catalogue.findById(form.trainingExerciseId()).orElseThrow(NotFoundException::new);
        day.addExercise(exercise, form.sets(), form.repMin(), form.repMax(), form.restSeconds());
    }

    @Transactional
    public void updateExercise(Long userId, Long programId, Long programExerciseId, ExerciseTargetForm form) {
        exercise(editable(userId, programId), programExerciseId)
                .changeTarget(form.sets(), form.repMin(), form.repMax(), form.restSeconds());
    }

    @Transactional
    public void removeExercise(Long userId, Long programId, Long programExerciseId) {
        ProgramExercise pe = exercise(editable(userId, programId), programExerciseId);
        pe.getDay().removeExercise(pe);
    }

    /** Switches to this programme: the current active one is archived (its history stays). */
    @Transactional
    public void activate(Long userId, Long programId) {
        Program p = editable(userId, programId);
        if (p.isActive()) return;
        if (p.getDays().stream().allMatch(d -> d.getExercises().isEmpty())) {
            throw new IllegalStateException("Add at least one exercise first");
        }
        programs.findByUserIdAndActiveTrue(userId).ifPresent(old -> {
            old.archive();
            programs.saveAndFlush(old); // only one active programme per user is allowed
        });
        p.activate();
    }

    /** Deletes an unfinished draft (never an active or archived programme). */
    @Transactional
    public void discardDraft(Long userId, Long programId) {
        Program p = editable(userId, programId);
        if (p.isDraft()) {
            programs.delete(p);
        }
    }

    private Program editable(Long userId, Long programId) {
        Program p = programs.findByIdAndUserId(programId, userId).orElseThrow(NotFoundException::new);
        if (!p.isActive() && !p.isDraft()) {
            throw new NotFoundException(); // archived programmes are read-only history
        }
        return p;
    }

    private static ProgramDay day(Program p, Long dayId) {
        return p.getDays().stream().filter(d -> d.getId().equals(dayId)).findFirst().orElseThrow(NotFoundException::new);
    }

    private static ProgramExercise exercise(Program p, Long programExerciseId) {
        return p.getDays().stream().flatMap(d -> d.getExercises().stream())
                .filter(pe -> pe.getId().equals(programExerciseId)).findFirst().orElseThrow(NotFoundException::new);
    }

    private List<ProgramEditorView.OptionGroup> exerciseOptions() {
        Map<MuscleGroup, List<ProgramEditorView.Option>> byMuscle = new LinkedHashMap<>();
        for (MuscleGroup g : MuscleGroup.values()) byMuscle.put(g, new ArrayList<>());
        catalogue.findAll().stream()
                .sorted(java.util.Comparator.comparing(TrainingExercise::getName))
                .forEach(te -> {
                    List<MuscleGroup> primary = te.getPrimaryMuscles();
                    if (!primary.isEmpty()) {
                        byMuscle.get(primary.get(0)).add(new ProgramEditorView.Option(te.getId(), te.getName()));
                    }
                });
        return byMuscle.entrySet().stream().filter(e -> !e.getValue().isEmpty())
                .map(e -> new ProgramEditorView.OptionGroup(e.getKey().getLabel(), e.getValue())).toList();
    }

    private static String clean(String value, int max, String fallback) {
        String v = value == null ? "" : value.strip();
        if (v.isEmpty()) return fallback;
        return v.length() > max ? v.substring(0, max) : v;
    }
}
