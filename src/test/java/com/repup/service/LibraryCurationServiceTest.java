package com.repup.service;

import com.repup.service.LibraryCurationService.Candidate;
import com.repup.service.LibraryCurationService.Decision;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class LibraryCurationServiceTest {

    private static Candidate ex(long id, String name, boolean image, int description, boolean muscles, boolean cardio, boolean used) {
        return new Candidate(id, (int) id, name, image, description, muscles, cardio, used);
    }

    private static Map<Long, Decision> decide(Candidate... all) {
        return LibraryCurationService.decide(List.of(all)).stream().collect(Collectors.toMap(Decision::id, d -> d));
    }

    @Test
    void namesThatOnlyDifferInPluralsCaseOrFillerWordsMatch() {
        assertThat(LibraryCurationService.normalise("Alternating Biceps Curls With Dumbbell"))
                .isEqualTo(LibraryCurationService.normalise("alternating bicep curl dumbbell"));
        assertThat(LibraryCurationService.normalise("Bent Over Rowing"))
                .isEqualTo(LibraryCurationService.normalise("Bent-over row"));
        assertThat(LibraryCurationService.normalise("Incline Bench Press"))
                .isNotEqualTo(LibraryCurationService.normalise("Bench Press"));
    }

    @Test
    void emptyEntriesAndCardioAreHidden() {
        Map<Long, Decision> d = decide(
                ex(1, "Bench Press", true, 0, true, false, false),
                ex(2, "Archer Pull Up", false, 20, true, false, false),     // no image, no real text
                ex(3, "Battle Ropes", true, 300, true, true, false),        // cardio
                ex(4, "Mystery Move", true, 300, false, false, false));     // no muscle data
        assertThat(d.get(1L).listed()).isTrue();
        assertThat(d.get(2L).listed()).isFalse();
        assertThat(d.get(3L).listed()).isFalse();
        assertThat(d.get(4L).listed()).isFalse();
    }

    @Test
    void duplicatesKeepTheCopyWithAnImageAndPointToIt() {
        Map<Long, Decision> d = decide(
                ex(10, "Alternating bicep curls", false, 400, true, false, false),
                ex(11, "Alternating Biceps Curls", true, 100, true, false, false));
        assertThat(d.get(11L).listed()).isTrue();
        assertThat(d.get(10L).listed()).isFalse();
        assertThat(d.get(10L).duplicateOf()).isEqualTo(11L);
    }

    @Test
    void exercisesUsedByOurProgrammesAlwaysStay() {
        Map<Long, Decision> d = decide(ex(20, "Dead Bug", false, 0, false, false, true));
        assertThat(d.get(20L).listed()).isTrue();
    }
}
