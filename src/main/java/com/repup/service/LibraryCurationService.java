package com.repup.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Keeps the public library tidy. wger is a community database: it has no popularity data, many
 * entries have no picture or text, some are cardio, and the same exercise is often entered twice
 * ("Alternating bicep curls" / "Alternating Biceps Curls"). After every sync this service decides
 * which exercises are "listed":
 * <ol>
 *   <li>it must have muscle data and an image or a real description (at least 80 characters);</li>
 *   <li>it must not be in the Cardio category (RepUp is a strength app);</li>
 *   <li>of several exercises with the same normalised name only the best one is kept
 *       (image first, then the longer description); the others point to it.</li>
 * </ol>
 * Exercises used by our training catalogue always stay listed. Nothing is deleted, so the next
 * sync can change its mind when wger data improves.
 */
@Service
public class LibraryCurationService {

    private static final Logger log = LoggerFactory.getLogger(LibraryCurationService.class);
    static final int MIN_DESCRIPTION = 80;
    private static final Set<String> STOP_WORDS = Set.of("with", "the", "a", "an", "on", "and", "of", "in", "using", "for");
    private static final Map<String, String> SYNONYMS = Map.of("db", "dumbbell", "bb", "barbell", "rowing", "row",
            "biceps", "bicep", "triceps", "tricep", "pullup", "pull up", "pushup", "push up", "situp", "sit up");

    private final JdbcTemplate jdbc;

    public LibraryCurationService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** One row of the library, only what the rules need. */
    record Candidate(long id, int wgerId, String name, boolean hasImage, int descriptionLength,
                     boolean hasMuscles, boolean cardio, boolean usedByCatalogue) {
        boolean goodEnough() {
            return usedByCatalogue || (hasMuscles && !cardio && (hasImage || descriptionLength >= MIN_DESCRIPTION));
        }
    }

    /** The decision for one exercise. */
    record Decision(long id, boolean listed, Long duplicateOf) {
    }

    @Transactional
    public void curate() {
        List<Candidate> all = jdbc.query("""
                select e.id, e.wger_id, e.name, e.image_url is not null as has_image,
                       coalesce(length(e.description_html), 0) as description_length,
                       exists (select 1 from exercise_muscle m where m.exercise_id = e.id) as has_muscles,
                       coalesce(lower(c.name) = 'cardio', false) as cardio,
                       exists (select 1 from training_exercise t where t.exercise_id = e.id) as used
                from exercise e left join exercise_category c on c.id = e.category_id
                """, (rs, i) -> new Candidate(rs.getLong("id"), rs.getInt("wger_id"), rs.getString("name"),
                rs.getBoolean("has_image"), rs.getInt("description_length"), rs.getBoolean("has_muscles"),
                rs.getBoolean("cardio"), rs.getBoolean("used")));
        List<Decision> decisions = decide(all);
        jdbc.batchUpdate("update exercise set listed = ?, duplicate_of_id = ? where id = ?",
                decisions, 500, (ps, d) -> {
                    ps.setBoolean(1, d.listed());
                    ps.setObject(2, d.duplicateOf());
                    ps.setLong(3, d.id());
                });
        long listed = decisions.stream().filter(Decision::listed).count();
        log.info("Library curation: {} of {} exercises listed", listed, decisions.size());
    }

    /** The rules above, as pure Java so they can be unit-tested. */
    static List<Decision> decide(List<Candidate> all) {
        Comparator<Candidate> best = Comparator.comparing(Candidate::usedByCatalogue).reversed()
                .thenComparing(Comparator.comparing(Candidate::hasImage).reversed())
                .thenComparing(Comparator.comparingInt(Candidate::descriptionLength).reversed())
                .thenComparingInt(Candidate::wgerId);
        Map<String, List<Candidate>> byName = all.stream().filter(Candidate::goodEnough)
                .collect(Collectors.groupingBy(c -> normalise(c.name())));
        Map<Long, Long> duplicateOf = new HashMap<>();
        Set<Long> keep = new java.util.HashSet<>();
        for (List<Candidate> group : byName.values()) {
            List<Candidate> sorted = new ArrayList<>(group);
            sorted.sort(best);
            Candidate keeper = sorted.get(0);
            keep.add(keeper.id());
            for (Candidate c : sorted.subList(1, sorted.size())) {
                if (c.usedByCatalogue()) {
                    keep.add(c.id()); // never hide an exercise our programmes link to
                } else {
                    duplicateOf.put(c.id(), keeper.id());
                }
            }
        }
        // A hidden low-quality exercise with the same name as a kept one also redirects to it.
        Map<String, Long> keeperByName = new HashMap<>();
        for (Candidate c : all) if (keep.contains(c.id())) keeperByName.putIfAbsent(normalise(c.name()), c.id());
        List<Decision> out = new ArrayList<>();
        for (Candidate c : all) {
            boolean listed = keep.contains(c.id());
            Long dup = listed ? null : duplicateOf.getOrDefault(c.id(), keeperByName.get(normalise(c.name())));
            out.add(new Decision(c.id(), listed, dup));
        }
        return out;
    }

    /** "Alternating Biceps Curls With Dumbbell" → "alternating bicep curl dumbbell". */
    static String normalise(String name) {
        String s = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").strip();
        for (Map.Entry<String, String> e : SYNONYMS.entrySet()) {
            s = (" " + s + " ").replace(" " + e.getKey() + " ", " " + e.getValue() + " ").strip();
        }
        return Arrays.stream(s.split(" "))
                .filter(w -> !w.isEmpty() && !STOP_WORDS.contains(w))
                .map(w -> w.length() > 3 && w.endsWith("s") && !w.endsWith("ss") ? w.substring(0, w.length() - 1) : w)
                .collect(Collectors.joining(" "));
    }
}
