package com.repup.service;

import com.repup.domain.Exercise;
import com.repup.domain.Muscle;
import com.repup.dto.ExerciseCard;
import com.repup.dto.ExerciseDetail;
import com.repup.dto.FilterOption;
import com.repup.repository.EquipmentRepository;
import com.repup.repository.ExerciseRepository;
import com.repup.repository.MuscleRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/** Read-only access to the exercise library for the public pages. */
@Service
@Transactional(readOnly = true)
public class ExerciseService {

    public static final int PAGE_SIZE = 24;

    private final ExerciseRepository exercises;
    private final MuscleRepository muscles;
    private final EquipmentRepository equipment;

    public ExerciseService(ExerciseRepository exercises, MuscleRepository muscles, EquipmentRepository equipment) {
        this.exercises = exercises;
        this.muscles = muscles;
        this.equipment = equipment;
    }

    /** page is 0-based here; the URL uses 1-based numbers for people. */
    public Page<ExerciseCard> search(String q, String muscle, String equipmentSlug, int page) {
        String query = q == null ? "" : q.strip().toLowerCase(Locale.ROOT);
        return exercises.search(query, blankToEmpty(muscle), blankToEmpty(equipmentSlug),
                        PageRequest.of(Math.max(page, 0), PAGE_SIZE))
                .map(ExerciseService::toCard);
    }

    public Optional<ExerciseDetail> findDetail(String slug) {
        return exercises.findBySlug(slug).map(e -> {
            List<Long> primaryIds = e.getPrimaryMuscles().stream().map(Muscle::getId).toList();
            List<ExerciseCard> similar = primaryIds.isEmpty() ? List.of()
                    : exercises.findSimilar(primaryIds, e.getId(), PageRequest.of(0, 4)).stream()
                    .map(ExerciseService::toCard).toList();
            return new ExerciseDetail(e.getSlug(), e.getName(), e.getDescriptionHtml(), e.getImageUrl(),
                    categoryName(e), names(e.getPrimaryMuscles()), names(e.getSecondaryMuscles()),
                    e.getEquipment().stream().map(eq -> eq.getName()).sorted().toList(), similar);
        });
    }

    /** Muscles for the filter; several wger muscles can share an everyday name, so slugs are de-duplicated. */
    public List<FilterOption> muscleOptions() {
        Map<String, FilterOption> bySlug = new LinkedHashMap<>();
        muscles.findAllByOrderByNameAsc().forEach(m -> bySlug.putIfAbsent(m.getSlug(), new FilterOption(m.getSlug(), m.getName())));
        return List.copyOf(bySlug.values());
    }

    public List<FilterOption> equipmentOptions() {
        Map<String, FilterOption> bySlug = new LinkedHashMap<>();
        equipment.findAllByOrderByNameAsc().forEach(e -> bySlug.putIfAbsent(e.getSlug(), new FilterOption(e.getSlug(), e.getName())));
        return List.copyOf(bySlug.values());
    }

    private static ExerciseCard toCard(Exercise e) {
        return new ExerciseCard(e.getSlug(), e.getName(), e.getImageUrl(), categoryName(e), names(e.getPrimaryMuscles()));
    }

    private static String categoryName(Exercise e) {
        return e.getCategory() == null ? null : e.getCategory().getName();
    }

    private static List<String> names(List<Muscle> list) {
        return list.stream().map(Muscle::getName).distinct().toList();
    }

    private static String blankToEmpty(String s) {
        return s == null || s.isBlank() ? "" : s.strip();
    }
}
