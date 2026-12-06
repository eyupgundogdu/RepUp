package com.repup.service.generator;

import com.repup.domain.Goal;
import com.repup.domain.Level;
import com.repup.domain.MovementPattern;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.repup.domain.MovementPattern.*;

/**
 * Builds a weekly programme from the onboarding answers using fixed rules (SPEC §8).
 * Pure Java: no database, no randomness. The same answers always give the same programme,
 * which makes it easy to unit-test and to explain.
 * <p>
 * Steps: 1) pick the split for the number of days, 2) for each day, fill each pattern slot with
 * the first suitable exercise not used yet this week, 3) trim to the level's exercise count,
 * 4) set sets, reps and rest from goal and level.
 */
@Component
public class ProgramGenerator {

    // Day templates: each inner list is one slot; a slot with two patterns means "first one that fits".
    private static final List<List<MovementPattern>> FULL_A = slots(SQUAT, HORIZONTAL_PUSH, HORIZONTAL_PULL, VERTICAL_PUSH, CORE);
    private static final List<List<MovementPattern>> FULL_B = List.of(
            List.of(HINGE), List.of(VERTICAL_PULL), List.of(HORIZONTAL_PUSH), List.of(LUNGE), List.of(BICEPS, TRICEPS));
    private static final List<List<MovementPattern>> FULL_C = slots(SQUAT, VERTICAL_PUSH, HORIZONTAL_PULL, HAMSTRINGS_ISO, CORE);
    private static final List<List<MovementPattern>> UPPER = slots(HORIZONTAL_PUSH, HORIZONTAL_PULL, VERTICAL_PUSH, VERTICAL_PULL, TRICEPS, BICEPS);
    private static final List<List<MovementPattern>> LOWER = slots(SQUAT, HINGE, LUNGE, HAMSTRINGS_ISO, CALVES, CORE);
    private static final List<List<MovementPattern>> PUSH = slots(HORIZONTAL_PUSH, VERTICAL_PUSH, CHEST_ISO, SHOULDER_ISO, TRICEPS);
    private static final List<List<MovementPattern>> PULL = slots(VERTICAL_PULL, HORIZONTAL_PULL, HINGE, BICEPS);
    private static final List<List<MovementPattern>> LEGS = slots(SQUAT, LUNGE, QUADS_ISO, HAMSTRINGS_ISO, CALVES);

    private record DayTemplate(String name, List<List<MovementPattern>> slots) {
    }

    private record Split(String type, String label, List<DayTemplate> days) {
    }

    public GeneratedProgram generate(GeneratorInput input, List<CatalogueEntry> catalogue) {
        Split split = splitFor(input.daysPerWeek());
        List<CatalogueEntry> suitable = catalogue.stream()
                .filter(e -> e.fits(input.level(), input.equipmentAccess()))
                .sorted(Comparator.comparingInt(CatalogueEntry::sortOrder))
                .toList();

        Map<Long, Integer> usedThisWeek = new HashMap<>();
        List<GeneratedProgram.Day> days = new ArrayList<>();
        for (DayTemplate template : split.days()) {
            List<GeneratedProgram.Slot> slots = new ArrayList<>();
            for (List<MovementPattern> slot : template.slots()) {
                if (slots.size() == maxExercisesPerDay(input.level())) {
                    break; // trim the template from the end to fit the level's volume
                }
                pick(slot, suitable, usedThisWeek, slots).ifPresent(e -> {
                    usedThisWeek.merge(e.id(), 1, Integer::sum);
                    slots.add(toSlot(e, input));
                });
            }
            days.add(new GeneratedProgram.Day(template.name(), slots));
        }
        String name = split.label() + " – " + (input.goal() == Goal.STRENGTH ? "Strength" : "Muscle");
        return new GeneratedProgram(name, split.type(), days);
    }

    /**
     * Prefer an exercise not used yet this week (so "Upper B" gets alternatives to "Upper A");
     * if every option was used, take the least used one. Never repeat an exercise within one day.
     * Returns empty when nothing fits (the slot is dropped).
     */
    private Optional<CatalogueEntry> pick(List<MovementPattern> slot, List<CatalogueEntry> suitable,
                                          Map<Long, Integer> usedThisWeek, List<GeneratedProgram.Slot> today) {
        for (MovementPattern pattern : slot) {
            Optional<CatalogueEntry> choice = suitable.stream()
                    .filter(e -> e.pattern() == pattern)
                    .filter(e -> today.stream().noneMatch(s -> s.catalogueId() == e.id()))
                    .min(Comparator.comparingInt(e -> usedThisWeek.getOrDefault(e.id(), 0)));
            if (choice.isPresent()) {
                return choice;
            }
        }
        return Optional.empty();
    }

    private static GeneratedProgram.Slot toSlot(CatalogueEntry e, GeneratorInput input) {
        int[] reps = repRange(input.goal(), input.level(), e.compound());
        return new GeneratedProgram.Slot(e.id(), e.name(), e.compound(), sets(input.level(), e.compound()),
                reps[0], reps[1], restSeconds(input.goal(), e.compound()));
    }

    static Split splitFor(int days) {
        return switch (days) {
            case 2 -> new Split("FULL_BODY", "Full Body", List.of(
                    new DayTemplate("Full Body A", FULL_A), new DayTemplate("Full Body B", FULL_B)));
            case 3 -> new Split("FULL_BODY", "Full Body", List.of(
                    new DayTemplate("Full Body A", FULL_A), new DayTemplate("Full Body B", FULL_B),
                    new DayTemplate("Full Body C", FULL_C)));
            case 4 -> new Split("UPPER_LOWER", "Upper/Lower", List.of(
                    new DayTemplate("Upper A", UPPER), new DayTemplate("Lower A", LOWER),
                    new DayTemplate("Upper B", UPPER), new DayTemplate("Lower B", LOWER)));
            case 5 -> new Split("UPPER_LOWER_PPL", "Upper/Lower + Push/Pull/Legs", List.of(
                    new DayTemplate("Upper", UPPER), new DayTemplate("Lower", LOWER),
                    new DayTemplate("Push", PUSH), new DayTemplate("Pull", PULL), new DayTemplate("Legs", LEGS)));
            case 6 -> new Split("PUSH_PULL_LEGS", "Push/Pull/Legs", List.of(
                    new DayTemplate("Push A", PUSH), new DayTemplate("Pull A", PULL), new DayTemplate("Legs A", LEGS),
                    new DayTemplate("Push B", PUSH), new DayTemplate("Pull B", PULL), new DayTemplate("Legs B", LEGS)));
            default -> throw new IllegalArgumentException("Unsupported days per week: " + days);
        };
    }

    /** Volume by level: beginner 5, intermediate 6, advanced 7 exercises per day at most. */
    static int maxExercisesPerDay(Level level) {
        return switch (level) {
            case BEGINNER -> 5;
            case INTERMEDIATE -> 6;
            case ADVANCED -> 7;
        };
    }

    /** Working sets: beginner 3 compound / 2 isolation, intermediate 3, advanced 4 compound / 3 isolation. */
    static int sets(Level level, boolean compound) {
        return switch (level) {
            case BEGINNER -> compound ? 3 : 2;
            case INTERMEDIATE -> 3;
            case ADVANCED -> compound ? 4 : 3;
        };
    }

    /** Strength: compound 4–6 (advanced 3–5), isolation 6–10. Muscle: compound 8–12, isolation 10–15. */
    static int[] repRange(Goal goal, Level level, boolean compound) {
        if (goal == Goal.STRENGTH) {
            if (!compound) return new int[]{6, 10};
            return level == Level.ADVANCED ? new int[]{3, 5} : new int[]{4, 6};
        }
        return compound ? new int[]{8, 12} : new int[]{10, 15};
    }

    /** Rest: strength 180 s / 120 s, muscle 90 s / 60 s (compound / isolation). */
    public static int restSeconds(Goal goal, boolean compound) {
        if (goal == Goal.STRENGTH) return compound ? 180 : 120;
        return compound ? 90 : 60;
    }

    private static List<List<MovementPattern>> slots(MovementPattern... patterns) {
        return java.util.Arrays.stream(patterns).map(List::of).toList();
    }
}
