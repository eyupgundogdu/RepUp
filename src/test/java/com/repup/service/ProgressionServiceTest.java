package com.repup.service;

import com.repup.service.ProgressionService.SetResult;
import com.repup.service.ProgressionService.Suggestion;
import com.repup.service.ProgressionService.Target;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** One test per progression rule in SPEC §9. */
class ProgressionServiceTest {

    private final ProgressionService service = new ProgressionService();
    private final Target benchTarget = new Target(3, 8, 12, new BigDecimal("2.5"));

    private static SetResult set(String kg, int reps) {
        return new SetResult(new BigDecimal(kg), reps);
    }

    @Test
    void noHistoryGivesNoWeightOnlyTheRepTarget() {
        Suggestion s = service.suggest(benchTarget, List.of());
        assertThat(s.weightKg()).isNull();
        assertThat(s.reps()).isEqualTo(8);
        assertThat(s.message()).contains("pick a weight");
    }

    @Test
    void allSetsAtTopOfRangeAddsTheIncrement() {
        Suggestion s = service.suggest(benchTarget, List.of(List.of(set("60", 12), set("60", 12), set("60", 12))));
        assertThat(s.weightKg()).isEqualByComparingTo("62.5");
        assertThat(s.reps()).isEqualTo(8);
        assertThat(s.message()).isEqualTo("Hit 3×12 at 60 kg last time → try 62.5 kg.");
    }

    @Test
    void notEnoughSetsDoesNotCountAsTopOfRange() {
        Suggestion s = service.suggest(benchTarget, List.of(List.of(set("60", 12), set("60", 12))));
        assertThat(s.weightKg()).isEqualByComparingTo("60");
    }

    @Test
    void withinRangeKeepsWeightAndAddsOneRep() {
        Suggestion s = service.suggest(benchTarget, List.of(List.of(set("60", 10), set("60", 9), set("60", 9))));
        assertThat(s.weightKg()).isEqualByComparingTo("60");
        assertThat(s.reps()).isEqualTo(10);
    }

    @Test
    void belowMinimumTwiceInARowDeloadsTenPercent() {
        List<SetResult> bad = List.of(set("80", 6), set("80", 5), set("80", 5));
        Suggestion s = service.suggest(benchTarget, List.of(bad, bad));
        assertThat(s.weightKg()).isEqualByComparingTo("72.5"); // 72 rounded to nearest 2.5
        assertThat(s.message()).contains("drop 10%");
    }

    @Test
    void belowMinimumOnceDoesNotDeload() {
        Suggestion s = service.suggest(benchTarget, List.of(
                List.of(set("80", 6), set("80", 5), set("80", 5)),
                List.of(set("77.5", 9), set("77.5", 8), set("77.5", 8))));
        assertThat(s.weightKg()).isEqualByComparingTo("80");
    }

    @Test
    void bodyweightExercisesProgressByRepsOnly() {
        Suggestion s = service.suggest(new Target(3, 8, 12, BigDecimal.ZERO),
                List.of(List.of(set("0", 12), set("0", 11), set("0", 10))));
        assertThat(s.weightKg()).isEqualByComparingTo("0");
        assertThat(s.reps()).isEqualTo(13);
    }

    @Test
    void epleyEstimatedOneRepMax() {
        assertThat(ProgressionService.estimatedOneRepMax(new BigDecimal("100"), 5)).isEqualByComparingTo("116.7");
        assertThat(ProgressionService.estimatedOneRepMax(new BigDecimal("100"), 15)).isNull();
        assertThat(ProgressionService.estimatedOneRepMax(BigDecimal.ZERO, 5)).isNull();
    }

    @Test
    void roundsToNearestTwoAndAHalf() {
        assertThat(ProgressionService.roundToTwoAndHalf(new BigDecimal("71.2"))).isEqualByComparingTo("70");
        assertThat(ProgressionService.roundToTwoAndHalf(new BigDecimal("73.8"))).isEqualByComparingTo("75");
    }
}
