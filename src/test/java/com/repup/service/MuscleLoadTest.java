package com.repup.service;

import com.repup.domain.MuscleGroup;
import com.repup.dto.MuscleMapView.Level;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.repup.domain.MuscleGroup.CHEST;
import static com.repup.domain.MuscleGroup.SHOULDERS;
import static com.repup.domain.MuscleGroup.TRICEPS;
import static org.assertj.core.api.Assertions.assertThat;

class MuscleLoadTest {

    @Test
    void primaryMusclesCountFullAndSecondaryHalf() {
        MuscleLoad load = new MuscleLoad()
                .add(List.of(CHEST), List.of(TRICEPS, SHOULDERS), 4)   // bench press, 4 sets
                .add(List.of(TRICEPS), List.of(), 3);                  // pushdowns, 3 sets

        assertThat(load.setsFor(CHEST)).isEqualTo(4);
        assertThat(load.setsFor(TRICEPS)).isEqualTo(5);   // 2 from bench + 3
        assertThat(load.setsFor(SHOULDERS)).isEqualTo(2);
        assertThat(load.setsFor(MuscleGroup.QUADS)).isZero();
    }

    @Test
    void colourBandsFollowTheTenToTwentySetsGuideline() {
        assertThat(MuscleLoad.level(0)).isEqualTo(Level.NONE);
        assertThat(MuscleLoad.level(9.5)).isEqualTo(Level.LOW);
        assertThat(MuscleLoad.level(10)).isEqualTo(Level.GOOD);
        assertThat(MuscleLoad.level(20)).isEqualTo(Level.GOOD);
        assertThat(MuscleLoad.level(20.5)).isEqualTo(Level.HIGH);
    }

    @Test
    void viewHasOneEntryPerMuscleGroupWithTooltipText() {
        var view = new MuscleLoad().add(List.of(CHEST), List.of(), 12).toView();
        assertThat(view.entries()).hasSize(MuscleGroup.values().length);
        assertThat(view.title("CHEST")).isEqualTo("Chest: 12 sets – Good");
        assertThat(view.css("CHEST")).isEqualTo("mm-good");
        assertThat(view.css("CALVES")).isEqualTo("mm-none");
    }

    @Test
    void wgerMusclesMapOntoOurGroups() {
        assertThat(MuscleGroup.fromWgerId(4)).contains(CHEST);
        assertThat(MuscleGroup.fromWgerId(13)).contains(MuscleGroup.BICEPS);   // brachialis
        assertThat(MuscleGroup.fromWgerId(15)).contains(MuscleGroup.CALVES);   // soleus
    }
}
