package com.repup.service.wger;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.repup.domain.Equipment;
import com.repup.domain.Exercise;
import com.repup.domain.ExerciseCategory;
import com.repup.domain.Muscle;
import com.repup.domain.MuscleLink;
import com.repup.repository.EquipmentRepository;
import com.repup.repository.ExerciseCategoryRepository;
import com.repup.repository.ExerciseRepository;
import com.repup.repository.MuscleRepository;
import com.repup.service.LibraryLinkService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Copies the exercise library from the public wger API (https://wger.de/api/v2/) into our database.
 * Only the back-end talks to wger; pages read our own tables (assignment requirement, SPEC §7).
 * <p>
 * It runs once after start-up when the table is empty, and then every Monday at 03:00.
 * If wger is down, the error is logged and the site keeps working with the data it already has.
 */
@Service
public class WgerSyncService {

    private static final Logger log = LoggerFactory.getLogger(WgerSyncService.class);

    private final RestClient http;
    private final ObjectMapper json;
    private final TransactionTemplate tx;
    private final ExerciseRepository exercises;
    private final MuscleRepository muscles;
    private final EquipmentRepository equipment;
    private final ExerciseCategoryRepository categories;
    private final LibraryLinkService libraryLinks;
    private final com.repup.service.LibraryCurationService curation;
    private final JdbcTemplate jdbc;
    private final boolean syncOnStartup;
    private final String baseUrl;
    private final AtomicBoolean running = new AtomicBoolean(false);

    public WgerSyncService(RestClient.Builder builder, ObjectMapper json, TransactionTemplate tx,
                           ExerciseRepository exercises, MuscleRepository muscles,
                           EquipmentRepository equipment, ExerciseCategoryRepository categories,
                           LibraryLinkService libraryLinks, com.repup.service.LibraryCurationService curation,
                           JdbcTemplate jdbc,
                           @Value("${app.wger.base-url:https://wger.de/api/v2}") String baseUrl,
                           @Value("${app.wger.sync-on-startup:true}") boolean syncOnStartup) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofSeconds(10));
        factory.setReadTimeout(Duration.ofSeconds(30));
        this.http = builder.requestFactory(factory)
                .defaultHeader("User-Agent", "RepUp/1.0 (university coursework)")
                .defaultHeader("Accept", "application/json")
                .build();
        this.json = json;
        this.tx = tx;
        this.exercises = exercises;
        this.muscles = muscles;
        this.equipment = equipment;
        this.categories = categories;
        this.libraryLinks = libraryLinks;
        this.curation = curation;
        this.jdbc = jdbc;
        this.baseUrl = baseUrl;
        this.syncOnStartup = syncOnStartup;
    }

    /**
     * On start-up: sync when no sync has ever finished (first deploy, or the first sync was cut off
     * by a restart). Otherwise just link any new catalogue rows to the library.
     */
    @Async
    @EventListener(ApplicationReadyEvent.class)
    public void syncIfNeverCompleted() {
        Integer finishedRuns = jdbc.queryForObject("select count(*) from wger_sync_run", Integer.class);
        if (syncOnStartup && (finishedRuns == null || finishedRuns == 0)) {
            log.info("No completed wger sync yet, starting one");
            syncAll();
        } else if (exercises.count() > 0) {
            libraryLinks.linkUnmatched(); // catalogue rows added by a newer migration get linked too
            curation.curate();            // rules may have changed with a new version
        }
    }

    /** Weekly refresh, so new or corrected wger exercises appear (Monday 03:00 server time). */
    @Scheduled(cron = "${app.wger.sync-cron:0 0 3 * * MON}")
    public void weeklySync() {
        syncAll();
    }

    /** Admin button: runs the same sync in the background so the request returns at once. */
    @Async
    public void syncInBackground() {
        syncAll();
    }

    public boolean isRunning() {
        return running.get();
    }

    /** When the last sync finished and how many exercises it saved; empty if none has finished. */
    public Optional<java.util.Map<String, Object>> lastRun() {
        return jdbc.queryForList("select finished_at, saved from wger_sync_run order by finished_at desc limit 1")
                .stream().findFirst();
    }

    /** Pages through the whole wger list. Returns how many exercises were saved. */
    public int syncAll() {
        if (!running.compareAndSet(false, true)) {
            log.info("wger sync already running, skipping");
            return 0;
        }
        int saved = 0;
        int skipped = 0;
        try {
            String next = baseUrl + "/exerciseinfo/?limit=100&offset=0";
            while (next != null) {
                JsonNode page = fetchWithRetry(next);
                List<WgerExerciseData> items = new ArrayList<>();
                for (JsonNode item : page.path("results")) {
                    Optional<WgerExerciseData> data = WgerExerciseParser.parse(item);
                    if (data.isPresent()) {
                        items.add(data.get());
                    } else {
                        skipped++;
                    }
                }
                Integer count = tx.execute(status -> saveAll(items));
                saved += count == null ? 0 : count;
                next = page.path("next").isTextual() ? page.path("next").asText() : null;
                if (next != null) {
                    Thread.sleep(300); // be polite to a free, volunteer-run API
                }
            }
            log.info("wger sync finished: {} exercises saved, {} skipped (no English name)", saved, skipped);
            jdbc.update("insert into wger_sync_run (saved) values (?)", saved);
            libraryLinks.linkUnmatched();
            curation.curate();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            log.error("wger sync failed after saving {} exercises: {}", saved, e.toString());
        } finally {
            running.set(false);
        }
        return saved;
    }

    private JsonNode fetchWithRetry(String url) throws Exception {
        Exception last = null;
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                String body = http.get().uri(java.net.URI.create(url)).retrieve().body(String.class);
                return json.readTree(body);
            } catch (Exception e) {
                last = e;
                log.warn("wger request failed (attempt {}/3): {}", attempt, e.toString());
                Thread.sleep(2000L * attempt);
            }
        }
        throw last;
    }

    private int saveAll(List<WgerExerciseData> items) {
        for (WgerExerciseData data : items) {
            save(data);
        }
        return items.size();
    }

    /** Insert or update one exercise, matched by its wger id ("upsert"). */
    void save(WgerExerciseData data) {
        ExerciseCategory category = null;
        if (data.category() != null) {
            category = categories.findByWgerId(data.category().wgerId())
                    .orElseGet(() -> new ExerciseCategory(data.category().wgerId()));
            category.setName(data.category().name());
            category = categories.save(category);
        }

        List<MuscleLink> links = new ArrayList<>();
        for (WgerExerciseData.MuscleData m : data.muscles()) {
            Muscle muscle = muscles.findByWgerId(m.wgerId()).orElseGet(() -> new Muscle(m.wgerId()));
            muscle.update(m.name(), WgerExerciseParser.slugify(m.name()), m.front());
            links.add(new MuscleLink(muscles.save(muscle), m.primary()));
        }

        Set<Equipment> kit = new LinkedHashSet<>();
        for (WgerExerciseData.Ref e : data.equipment()) {
            Equipment item = equipment.findByWgerId(e.wgerId()).orElseGet(() -> new Equipment(e.wgerId()));
            item.update(e.name(), WgerExerciseParser.slugify(e.name()));
            kit.add(equipment.save(item));
        }

        Exercise exercise = exercises.findByWgerId(data.wgerId()).orElseGet(() -> new Exercise(data.wgerId()));
        String slug = uniqueSlug(data.name(), data.wgerId());
        exercise.update(data.name(), slug, data.descriptionHtml(), category, data.imageUrl(), links, kit);
        exercises.save(exercise);
    }

    /** Two wger exercises can share a name; the second one gets its wger id appended. */
    private String uniqueSlug(String name, int wgerId) {
        String base = WgerExerciseParser.slugify(name);
        return exercises.findBySlug(base)
                .filter(other -> other.getWgerId() != wgerId)
                .map(other -> base + "-" + wgerId)
                .orElse(base);
    }
}
