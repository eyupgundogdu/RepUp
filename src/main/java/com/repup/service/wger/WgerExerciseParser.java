package com.repup.service.wger;

import com.fasterxml.jackson.databind.JsonNode;
import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Turns one item of wger's {@code /api/v2/exerciseinfo/} response into {@link WgerExerciseData}.
 * It is deliberately forgiving: a missing field is skipped instead of failing the whole sync.
 */
public final class WgerExerciseParser {

    /** wger's language id for English. */
    static final int ENGLISH = 2;

    private WgerExerciseParser() {
    }

    /** Returns empty when the exercise has no English name (we only show English content). */
    public static Optional<WgerExerciseData> parse(JsonNode item) {
        int id = item.path("id").asInt(0);
        if (id <= 0) {
            return Optional.empty();
        }
        // Newer API versions call the list "translations", older ones "exercises".
        JsonNode translations = item.has("translations") ? item.path("translations") : item.path("exercises");
        JsonNode english = null;
        for (JsonNode t : translations) {
            if (t.path("language").asInt() == ENGLISH && !t.path("name").asText("").isBlank()) {
                english = t;
                break;
            }
        }
        if (english == null) {
            return Optional.empty();
        }

        String name = truncate(english.path("name").asText().strip(), 150);
        String description = sanitise(english.path("description").asText(""));

        WgerExerciseData.Ref category = null;
        JsonNode cat = item.path("category");
        if (cat.path("id").asInt(0) > 0) {
            category = new WgerExerciseData.Ref(cat.path("id").asInt(), cat.path("name").asText("Other"));
        }

        List<WgerExerciseData.MuscleData> muscles = new ArrayList<>();
        addMuscles(item.path("muscles"), true, muscles);
        addMuscles(item.path("muscles_secondary"), false, muscles);

        List<WgerExerciseData.Ref> equipment = new ArrayList<>();
        for (JsonNode e : item.path("equipment")) {
            if (e.path("id").asInt(0) > 0) {
                equipment.add(new WgerExerciseData.Ref(e.path("id").asInt(), e.path("name").asText("Other")));
            }
        }

        return Optional.of(new WgerExerciseData(id, name, description, category, muscles, equipment,
                pickImage(item.path("images"))));
    }

    private static void addMuscles(JsonNode list, boolean primary, List<WgerExerciseData.MuscleData> out) {
        for (JsonNode m : list) {
            int id = m.path("id").asInt(0);
            if (id <= 0 || out.stream().anyMatch(x -> x.wgerId() == id)) {
                continue; // a muscle listed as both primary and secondary keeps the primary role
            }
            // "name" is the Latin name (e.g. "Pectoralis major"); "name_en" is the everyday one ("Chest").
            String name = m.path("name_en").asText("");
            if (name.isBlank()) {
                name = m.path("name").asText("Muscle " + id);
            }
            out.add(new WgerExerciseData.MuscleData(id, name.strip(), m.path("is_front").asBoolean(true), primary));
        }
    }

    /** The image marked as main, otherwise the first one, otherwise none. Only https URLs are kept. */
    private static String pickImage(JsonNode images) {
        String first = null;
        for (JsonNode img : images) {
            String url = img.path("image").asText("");
            if (!url.startsWith("https://")) {
                continue;
            }
            if (img.path("is_main").asBoolean(false)) {
                return truncate(url, 500);
            }
            if (first == null) {
                first = url;
            }
        }
        return first == null ? null : truncate(first, 500);
    }

    /**
     * wger descriptions are user-contributed HTML. jsoup keeps only harmless tags
     * (p, ul, li, strong, em, ...) and removes scripts, event handlers and styles, so the
     * result is safe to render with th:utext.
     */
    public static String sanitise(String html) {
        if (html == null || html.isBlank()) {
            return null;
        }
        String clean = Jsoup.clean(html, Safelist.basic()).strip();
        return clean.isEmpty() ? null : clean;
    }

    /** "Bench Press (Dumbbell)" becomes "bench-press-dumbbell". */
    public static String slugify(String text) {
        String ascii = Normalizer.normalize(text, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        String slug = ascii.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        return truncate(slug.isEmpty() ? "item" : slug, 140);
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max);
    }
}
