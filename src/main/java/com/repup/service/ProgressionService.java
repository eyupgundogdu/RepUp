package com.repup.service;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Suggests the weight and reps for the next workout with "double progression" (SPEC §9):
 * first add reps inside the range, and when every set reaches the top of the range, add weight.
 * Pure Java with no database access, so every rule has a unit test.
 */
@Service
public class ProgressionService {

    private static final BigDecimal TWO_AND_HALF = new BigDecimal("2.5");

    /** One logged set. */
    public record SetResult(BigDecimal weightKg, int reps) {
    }

    /** The target for this exercise from the programme. */
    public record Target(int sets, int repMin, int repMax, BigDecimal loadIncrementKg) {
    }

    /** weightKg is null when there is no history (the user picks a starting weight). */
    public record Suggestion(BigDecimal weightKg, int reps, String message) {
    }

    /**
     * @param history earlier sessions of this exercise, newest first; each is that session's sets in order
     */
    public Suggestion suggest(Target target, List<List<SetResult>> history) {
        List<List<SetResult>> sessions = history.stream().filter(s -> !s.isEmpty()).toList();
        if (sessions.isEmpty()) {
            return new Suggestion(null, target.repMin(),
                    "First time: pick a weight you can lift for " + target.repMin() + "–" + target.repMax() + " reps.");
        }
        List<SetResult> last = sessions.get(0);
        BigDecimal weight = topWeight(last);
        int lowestReps = last.stream().filter(s -> s.weightKg().compareTo(weight) == 0)
                .mapToInt(SetResult::reps).min().orElse(0);
        boolean allSetsAtTop = last.size() >= target.sets()
                && last.stream().allMatch(s -> s.weightKg().compareTo(weight) == 0 && s.reps() >= target.repMax());

        // Bodyweight exercises: progress by reps only.
        if (weight.signum() == 0) {
            int best = last.stream().mapToInt(SetResult::reps).max().orElse(target.repMin());
            return new Suggestion(BigDecimal.ZERO, best + 1, "Bodyweight: aim for " + (best + 1) + " reps on your best set.");
        }

        if (allSetsAtTop) {
            BigDecimal next = weight.add(target.loadIncrementKg());
            return new Suggestion(next, target.repMin(), "Hit " + last.size() + "×" + target.repMax() + " at "
                    + kg(weight) + " last time → try " + kg(next) + ".");
        }

        if (sessions.size() >= 2 && belowRange(last, target) && belowRange(sessions.get(1), target)
                && topWeight(sessions.get(1)).compareTo(weight) == 0) {
            BigDecimal deload = roundToTwoAndHalf(weight.multiply(new BigDecimal("0.9")));
            return new Suggestion(deload, target.repMin(), "Below " + target.repMin()
                    + " reps twice in a row → drop 10% to " + kg(deload) + " and build back up.");
        }

        int aim = Math.min(Math.max(lowestReps + 1, target.repMin()), target.repMax());
        return new Suggestion(weight, aim, "Stay at " + kg(weight) + " and aim for " + aim + " reps on at least one set.");
    }

    /** Estimated one-rep max (Epley): weight × (1 + reps / 30). Only meaningful for 1–12 reps. */
    public static BigDecimal estimatedOneRepMax(BigDecimal weightKg, int reps) {
        if (reps < 1 || reps > 12 || weightKg.signum() == 0) {
            return null;
        }
        return weightKg.multiply(BigDecimal.ONE.add(BigDecimal.valueOf(reps).divide(BigDecimal.valueOf(30), 6, RoundingMode.HALF_UP)))
                .setScale(1, RoundingMode.HALF_UP);
    }

    static BigDecimal roundToTwoAndHalf(BigDecimal kg) {
        return kg.divide(TWO_AND_HALF, 0, RoundingMode.HALF_UP).multiply(TWO_AND_HALF).setScale(1, RoundingMode.HALF_UP);
    }

    private static boolean belowRange(List<SetResult> session, Target target) {
        return session.stream().anyMatch(s -> s.reps() < target.repMin());
    }

    private static BigDecimal topWeight(List<SetResult> session) {
        return session.stream().map(SetResult::weightKg).max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);
    }

    public static String kg(BigDecimal weight) {
        return weight.stripTrailingZeros().toPlainString() + " kg";
    }
}
