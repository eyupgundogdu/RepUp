package com.repup.service.generator;

import com.repup.domain.EquipmentAccess;
import com.repup.domain.Goal;
import com.repup.domain.Level;
import com.repup.domain.MovementPattern;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Unit tests for the programme rules (SPEC §8). The catalogue is read from the real seed
 * migration (V3__programs.sql), so these tests also check that the seed data makes sense.
 */
class ProgramGeneratorTest {

    private static List<CatalogueEntry> catalogue;
    private static Map<Long, CatalogueEntry> byId;
    private final ProgramGenerator generator = new ProgramGenerator();

    @BeforeAll
    static void loadSeedCatalogue() throws Exception {
        String sql = Files.readString(Path.of("src/main/resources/db/migration/V3__programs.sql"));
        Pattern token = Pattern.compile("'([^']*)'|([A-Z0-9.]+)");
        catalogue = new ArrayList<>();
        long id = 1;
        for (String line : sql.lines().filter(l -> l.startsWith("('")).toList()) {
            List<String> t = new ArrayList<>();
            Matcher m = token.matcher(line);
            while (m.find()) t.add(m.group(1) != null ? m.group(1) : m.group(2));
            Set<EquipmentAccess> access = EnumSet.noneOf(EquipmentAccess.class);
            if (t.get(5).equals("TRUE")) access.add(EquipmentAccess.FULL_GYM);
            if (t.get(6).equals("TRUE")) access.add(EquipmentAccess.DUMBBELLS);
            if (t.get(7).equals("TRUE")) access.add(EquipmentAccess.BODYWEIGHT);
            catalogue.add(new CatalogueEntry(id++, t.get(1), MovementPattern.valueOf(t.get(2)),
                    t.get(3).equals("TRUE"), Level.valueOf(t.get(4)), access, Integer.parseInt(t.get(9))));
        }
        byId = catalogue.stream().collect(Collectors.toMap(CatalogueEntry::id, Function.identity()));
    }

    private GeneratedProgram generate(Goal goal, Level level, int days, EquipmentAccess access) {
        return generator.generate(new GeneratorInput(goal, level, days, access), catalogue);
    }

    @Test
    void seedHasAboutFiftyExercisesCoveringEveryPattern() {
        assertThat(catalogue).hasSizeGreaterThanOrEqualTo(50);
        assertThat(catalogue.stream().map(CatalogueEntry::pattern).collect(Collectors.toSet()))
                .containsAll(EnumSet.allOf(MovementPattern.class));
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 3, 4, 5, 6})
    void numberOfDaysMatchesTheAnswer(int days) {
        assertThat(generate(Goal.MUSCLE, Level.INTERMEDIATE, days, EquipmentAccess.FULL_GYM).days()).hasSize(days);
    }

    @Test
    void splitDependsOnDaysPerWeek() {
        assertThat(generate(Goal.MUSCLE, Level.BEGINNER, 3, EquipmentAccess.FULL_GYM).splitType()).isEqualTo("FULL_BODY");
        GeneratedProgram four = generate(Goal.MUSCLE, Level.BEGINNER, 4, EquipmentAccess.FULL_GYM);
        assertThat(four.splitType()).isEqualTo("UPPER_LOWER");
        assertThat(four.days()).extracting(GeneratedProgram.Day::name).containsExactly("Upper A", "Lower A", "Upper B", "Lower B");
        assertThat(generate(Goal.MUSCLE, Level.BEGINNER, 6, EquipmentAccess.FULL_GYM).splitType()).isEqualTo("PUSH_PULL_LEGS");
    }

    @Test
    void fullBodyAStartsWithASquatAndCompoundsComeFirst() {
        GeneratedProgram.Day dayA = generate(Goal.STRENGTH, Level.BEGINNER, 3, EquipmentAccess.FULL_GYM).days().get(0);
        assertThat(dayA.exercises().get(0).exerciseName()).isEqualTo("Barbell Back Squat");
        assertThat(dayA.exercises().get(0).compound()).isTrue();
    }

    @ParameterizedTest
    @EnumSource(EquipmentAccess.class)
    void onlyUsesExercisesThatFitTheEquipment(EquipmentAccess access) {
        for (int days = 2; days <= 6; days++) {
            generate(Goal.MUSCLE, Level.ADVANCED, days, access).days().forEach(day -> {
                assertThat(day.exercises()).as(day.name()).isNotEmpty();
                day.exercises().forEach(s -> assertThat(byId.get(s.catalogueId()).equipmentAccess()).contains(access));
            });
        }
    }

    @Test
    void beginnersDoNotGetAdvancedExercises() {
        generate(Goal.STRENGTH, Level.BEGINNER, 6, EquipmentAccess.BODYWEIGHT).days().forEach(day ->
                day.exercises().forEach(s -> assertThat(byId.get(s.catalogueId()).minLevel()).isEqualTo(Level.BEGINNER)));
    }

    @Test
    void volumeDependsOnLevel() {
        int maxBeginner = generate(Goal.MUSCLE, Level.BEGINNER, 4, EquipmentAccess.FULL_GYM).days().stream()
                .mapToInt(d -> d.exercises().size()).max().orElseThrow();
        assertThat(maxBeginner).isLessThanOrEqualTo(5);

        GeneratedProgram advanced = generate(Goal.MUSCLE, Level.ADVANCED, 4, EquipmentAccess.FULL_GYM);
        assertThat(advanced.days().get(0).exercises()).hasSize(6); // Upper has 6 slots, all fit in a full gym
        assertThat(advanced.days().get(0).exercises().get(0).sets()).isEqualTo(4);
    }

    @Test
    void secondUpperDayUsesAlternativeExercises() {
        GeneratedProgram p = generate(Goal.MUSCLE, Level.INTERMEDIATE, 4, EquipmentAccess.FULL_GYM);
        List<Long> upperA = p.days().get(0).exercises().stream().map(GeneratedProgram.Slot::catalogueId).toList();
        List<Long> upperB = p.days().get(2).exercises().stream().map(GeneratedProgram.Slot::catalogueId).toList();
        assertThat(upperB).doesNotContainAnyElementsOf(upperA);
    }

    @Test
    void noExerciseRepeatsWithinADay() {
        for (EquipmentAccess access : EquipmentAccess.values()) {
            generate(Goal.MUSCLE, Level.ADVANCED, 6, access).days().forEach(day ->
                    assertThat(day.exercises().stream().map(GeneratedProgram.Slot::catalogueId)).doesNotHaveDuplicates());
        }
    }

    @Test
    void repsAndRestFollowTheGoal() {
        GeneratedProgram.Slot strengthCompound = generate(Goal.STRENGTH, Level.INTERMEDIATE, 3, EquipmentAccess.FULL_GYM)
                .days().get(0).exercises().get(0);
        assertThat(strengthCompound.repMin()).isEqualTo(4);
        assertThat(strengthCompound.repMax()).isEqualTo(6);
        assertThat(strengthCompound.restSeconds()).isEqualTo(180);

        assertThat(ProgramGenerator.repRange(Goal.STRENGTH, Level.ADVANCED, true)).containsExactly(3, 5);
        assertThat(ProgramGenerator.repRange(Goal.MUSCLE, Level.BEGINNER, false)).containsExactly(10, 15);
        assertThat(ProgramGenerator.restSeconds(Goal.MUSCLE, false)).isEqualTo(60);
    }

    @Test
    void sameAnswersGiveTheSameProgramme() {
        assertThat(generate(Goal.MUSCLE, Level.BEGINNER, 3, EquipmentAccess.DUMBBELLS))
                .isEqualTo(generate(Goal.MUSCLE, Level.BEGINNER, 3, EquipmentAccess.DUMBBELLS));
    }

    @Test
    void rejectsInvalidDayCount() {
        assertThatThrownBy(() -> new GeneratorInput(Goal.MUSCLE, Level.BEGINNER, 7, EquipmentAccess.FULL_GYM))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
