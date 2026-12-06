package com.repup.service.wger;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/** Checks the wger parser against a saved sample of the real API response shape. */
class WgerExerciseParserTest {

    private JsonNode results;

    @BeforeEach
    void loadFixture() throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/wger/exerciseinfo-page.json")) {
            results = new ObjectMapper().readTree(in).path("results");
        }
    }

    @Test
    void readsEnglishNameCategoryMusclesEquipmentAndMainImage() {
        WgerExerciseData bench = WgerExerciseParser.parse(results.get(0)).orElseThrow();

        assertThat(bench.wgerId()).isEqualTo(73);
        assertThat(bench.name()).isEqualTo("Bench Press");
        assertThat(bench.category().name()).isEqualTo("Chest");
        assertThat(bench.imageUrl()).isEqualTo("https://wger.de/media/exercise-images/73/main.png");
        assertThat(bench.equipment()).extracting(WgerExerciseData.Ref::name).containsExactly("Barbell", "Bench");
        // Chest is listed as both primary and secondary: it stays primary and is not duplicated.
        assertThat(bench.muscles()).extracting(WgerExerciseData.MuscleData::name).containsExactly("Chest", "Triceps");
        assertThat(bench.muscles().get(0).primary()).isTrue();
        assertThat(bench.muscles().get(1).primary()).isFalse();
    }

    @Test
    void descriptionIsSanitised() {
        String html = WgerExerciseParser.parse(results.get(0)).orElseThrow().descriptionHtml();

        assertThat(html).contains("<p>Lie on the bench.</p>").contains("<strong>up</strong>");
        assertThat(html).doesNotContain("<script").doesNotContain("onclick").doesNotContain("alert");
    }

    @Test
    void skipsExercisesWithoutEnglishTranslation() {
        assertThat(WgerExerciseParser.parse(results.get(1))).isEmpty();
    }

    @Test
    void supportsOlderFieldNameAndFallsBackToLatinMuscleName() {
        Optional<WgerExerciseData> crunches = WgerExerciseParser.parse(results.get(2));

        assertThat(crunches).isPresent();
        assertThat(crunches.get().name()).isEqualTo("Crunches");
        assertThat(crunches.get().muscles().get(0).name()).isEqualTo("Rectus abdominis");
        assertThat(crunches.get().descriptionHtml()).isNull();
        assertThat(crunches.get().imageUrl()).as("non-https images are ignored").isNull();
    }

    @Test
    void slugifyMakesUrlSafeSlugs() {
        assertThat(WgerExerciseParser.slugify("Bench Press (Dumbbell)")).isEqualTo("bench-press-dumbbell");
        assertThat(WgerExerciseParser.slugify("Développé  couché!")).isEqualTo("developpe-couche");
        assertThat(WgerExerciseParser.slugify("???")).isEqualTo("item");
    }
}
