package com.repup.service;

import com.repup.domain.MuscleGroup;
import com.repup.dto.MuscleMapView;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Weekly sets per muscle group, for the heatmap. Pure Java, unit-tested (MuscleLoadTest).
 *
 * <p>A set counts 1 for each primary muscle and 0.5 for each secondary muscle (a bench press set
 * is one chest set and half a triceps set). The colour bands follow the common evidence-based
 * guideline of about 10–20 hard sets per muscle per week for muscle growth (Schoenfeld, Ogborn
 * &amp; Krieger, 2017): under 10 is "low" (blue), 10–20 is "good" (green), over 20 is "very high" (red).
 */
public final class MuscleLoad {

    public static final double GOOD_FROM = 10;
    public static final double HIGH_ABOVE = 20;

    private final Map<MuscleGroup, Double> sets = new EnumMap<>(MuscleGroup.class);

    /** Adds {@code count} sets of an exercise that trains these muscles. */
    public MuscleLoad add(List<MuscleGroup> primary, List<MuscleGroup> secondary, double count) {
        primary.forEach(m -> sets.merge(m, count, Double::sum));
        secondary.stream().filter(m -> !primary.contains(m)).forEach(m -> sets.merge(m, count / 2, Double::sum));
        return this;
    }

    public double setsFor(MuscleGroup group) {
        return sets.getOrDefault(group, 0.0);
    }

    public static MuscleMapView.Level level(double sets) {
        if (sets <= 0) return MuscleMapView.Level.NONE;
        if (sets < GOOD_FROM) return MuscleMapView.Level.LOW;
        if (sets <= HIGH_ABOVE) return MuscleMapView.Level.GOOD;
        return MuscleMapView.Level.HIGH;
    }

    public MuscleMapView toView() {
        List<MuscleMapView.Entry> entries = new ArrayList<>();
        for (MuscleGroup g : MuscleGroup.values()) {
            double s = setsFor(g);
            entries.add(new MuscleMapView.Entry(g.name(), g.getLabel(), s, level(s)));
        }
        return new MuscleMapView(entries);
    }

    /** For an exercise page: primary muscles strong, secondary muscles light. */
    public static MuscleMapView highlight(List<MuscleGroup> primary, List<MuscleGroup> secondary) {
        List<MuscleMapView.Entry> entries = new ArrayList<>();
        for (MuscleGroup g : MuscleGroup.values()) {
            MuscleMapView.Level l = primary.contains(g) ? MuscleMapView.Level.PRIMARY
                    : secondary.contains(g) ? MuscleMapView.Level.SECONDARY : MuscleMapView.Level.NONE;
            entries.add(new MuscleMapView.Entry(g.name(), g.getLabel(), 0, l));
        }
        return new MuscleMapView(entries);
    }
}
