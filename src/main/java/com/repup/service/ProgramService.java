package com.repup.service;

import com.repup.domain.AppUser;
import com.repup.domain.Program;
import com.repup.domain.ProgramDay;
import com.repup.domain.TrainingExercise;
import com.repup.domain.UserProfile;
import com.repup.dto.OnboardingForm;
import com.repup.dto.ProgramView;
import com.repup.repository.ProgramRepository;
import com.repup.repository.TrainingExerciseRepository;
import com.repup.repository.UserProfileRepository;
import com.repup.service.generator.CatalogueEntry;
import com.repup.service.generator.GeneratedProgram;
import com.repup.service.generator.GeneratorInput;
import com.repup.service.generator.ProgramGenerator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Onboarding and programmes. Every method takes the logged-in user's id and only touches
 * that user's rows, so one user can never see or change another user's programme (FR-6).
 */
@Service
public class ProgramService {

    private final UserProfileRepository profiles;
    private final ProgramRepository programs;
    private final TrainingExerciseRepository catalogue;
    private final ProgramGenerator generator;

    public ProgramService(UserProfileRepository profiles, ProgramRepository programs,
                          TrainingExerciseRepository catalogue, ProgramGenerator generator) {
        this.profiles = profiles;
        this.programs = programs;
        this.catalogue = catalogue;
        this.generator = generator;
    }

    @Transactional(readOnly = true)
    public boolean hasCompletedOnboarding(Long userId) {
        return profiles.findByUserId(userId).map(UserProfile::isOnboardingCompleted).orElse(false);
    }

    @Transactional(readOnly = true)
    public OnboardingForm currentAnswers(Long userId) {
        return profiles.findByUserId(userId)
                .filter(UserProfile::isOnboardingCompleted)
                .map(p -> new OnboardingForm(p.getGoal(), p.getLevel(), p.getDaysPerWeek(), p.getEquipmentAccess()))
                .orElse(OnboardingForm.empty());
    }

    /**
     * Saves the answers and builds a new programme. An existing active programme is archived,
     * not deleted, so workout history that points to it keeps working (FR-9).
     */
    @Transactional
    public Program completeOnboarding(AppUser user, OnboardingForm form) {
        UserProfile profile = profiles.findByUserId(user.getId()).orElseGet(() -> new UserProfile(user));
        profile.completeOnboarding(form.goal(), form.level(), form.daysPerWeek(), form.equipmentAccess());
        profiles.save(profile);

        programs.findByUserIdAndActiveTrue(user.getId()).ifPresent(old -> {
            old.archive();
            programs.saveAndFlush(old); // flush first: only one active programme per user is allowed
        });

        List<TrainingExercise> all = catalogue.findAllByOrderBySortOrderAsc();
        Map<Long, TrainingExercise> byId = all.stream().collect(Collectors.toMap(TrainingExercise::getId, Function.identity()));
        GeneratedProgram generated = generator.generate(
                new GeneratorInput(form.goal(), form.level(), form.daysPerWeek(), form.equipmentAccess()),
                all.stream().map(ProgramService::toEntry).toList());

        Program program = new Program(user, generated.name(), generated.splitType(), form.goal(), form.level(),
                form.daysPerWeek());
        int dayIndex = 1;
        for (GeneratedProgram.Day d : generated.days()) {
            ProgramDay day = program.addDay(dayIndex++, d.name());
            for (GeneratedProgram.Slot s : d.exercises()) {
                day.addExercise(byId.get(s.catalogueId()), s.sets(), s.repMin(), s.repMax(),
                        profile.restFor(s.compound(), s.restSeconds()));
            }
        }
        return programs.save(program);
    }

    @Transactional(readOnly = true)
    public com.repup.dto.RestForm restTimes(Long userId) {
        return profiles.findByUserId(userId)
                .map(p -> new com.repup.dto.RestForm(p.getRestCompoundSeconds(), p.getRestIsolationSeconds()))
                .orElse(new com.repup.dto.RestForm(null, null));
    }

    /**
     * FR-17: saves the user's default rest times and applies them to the active programme at once.
     * "Programme default" (null) puts back the rest time for the user's goal.
     */
    @Transactional
    public void updateRestTimes(Long userId, com.repup.dto.RestForm form) {
        UserProfile profile = profiles.findByUserId(userId).orElseThrow(NotFoundException::new);
        profile.setRestTimes(form.compoundSeconds(), form.isolationSeconds());
        programs.findByUserIdAndActiveTrue(userId).ifPresent(p -> p.getDays().forEach(d -> d.getExercises().forEach(pe -> {
            boolean compound = pe.getExercise().isCompound();
            pe.changeRestSeconds(profile.restFor(compound, ProgramGenerator.restSeconds(p.getGoal(), compound)));
        })));
    }

    @Transactional(readOnly = true)
    public Optional<ProgramView> activeProgram(Long userId) {
        Optional<UserProfile> profile = profiles.findByUserId(userId);
        return programs.findByUserIdAndActiveTrue(userId).map(p -> new ProgramView(
                p.getId(), p.getName(), p.getGoal().getLabel(), p.getLevel().getLabel(),
                profile.map(UserProfile::getEquipmentAccess).map(e -> e.getLabel()).orElse(""),
                p.getDays().stream().map(d -> new ProgramView.Day(d.getId(), d.getName(),
                        d.getExercises().stream().map(pe -> new ProgramView.Item(
                                pe.getId(), pe.getExercise().getName(),
                                pe.getExercise().getLibraryExercise() == null ? null
                                        : pe.getExercise().getLibraryExercise().getSlug(),
                                pe.getSets(), pe.getRepMin(), pe.getRepMax(), pe.getRestSeconds())).toList()))
                        .toList()));
    }

    /** The exercise being swapped and the catalogue alternatives that fit the user's equipment and level. */
    public record SwapOptions(Long programExerciseId, String dayName, String currentName, List<Option> options) {
        public record Option(Long id, String name) {
        }
    }

    @Transactional(readOnly = true)
    public SwapOptions swapOptions(Long userId, Long programExerciseId) {
        com.repup.domain.ProgramExercise pe = ownProgramExercise(userId, programExerciseId);
        UserProfile profile = profiles.findByUserId(userId).orElseThrow(NotFoundException::new);
        List<SwapOptions.Option> options = catalogue.findAllByOrderBySortOrderAsc().stream()
                .filter(te -> te.getPattern() == pe.getExercise().getPattern())
                .filter(te -> !te.getId().equals(pe.getExercise().getId()))
                .filter(te -> te.getEquipmentAccess().contains(profile.getEquipmentAccess()))
                .filter(te -> te.getMinLevel().compareTo(profile.getLevel()) <= 0)
                .map(te -> new SwapOptions.Option(te.getId(), te.getName()))
                .toList();
        return new SwapOptions(pe.getId(), pe.getDay().getName(), pe.getExercise().getName(), options);
    }

    @Transactional
    public void swap(Long userId, Long programExerciseId, Long trainingExerciseId) {
        com.repup.domain.ProgramExercise pe = ownProgramExercise(userId, programExerciseId);
        boolean allowed = swapOptions(userId, programExerciseId).options().stream()
                .anyMatch(o -> o.id().equals(trainingExerciseId));
        if (!allowed) {
            throw new NotFoundException();
        }
        pe.swapExercise(catalogue.findById(trainingExerciseId).orElseThrow(NotFoundException::new));
    }

    /** Only exercises in the user's own active programme can be found. */
    private com.repup.domain.ProgramExercise ownProgramExercise(Long userId, Long programExerciseId) {
        return programs.findByUserIdAndActiveTrue(userId).stream()
                .flatMap(p -> p.getDays().stream())
                .flatMap(d -> d.getExercises().stream())
                .filter(pe -> pe.getId().equals(programExerciseId))
                .findFirst().orElseThrow(NotFoundException::new);
    }

    private static CatalogueEntry toEntry(TrainingExercise te) {
        return new CatalogueEntry(te.getId(), te.getName(), te.getPattern(), te.isCompound(), te.getMinLevel(),
                te.getEquipmentAccess(), te.getSortOrder());
    }
}
