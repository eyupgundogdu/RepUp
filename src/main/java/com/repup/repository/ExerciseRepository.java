package com.repup.repository;

import com.repup.domain.Exercise;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ExerciseRepository extends JpaRepository<Exercise, Long> {

    Optional<Exercise> findByWgerId(int wgerId);

    boolean existsBySlug(String slug);

    long countByListedTrue();

    /** Used to link our curated catalogue to the wger library by exercise name. */
    Optional<Exercise> findFirstByNameIgnoreCaseOrderByIdAsc(String name);

    @EntityGraph(attributePaths = {"category", "equipment"})
    Optional<Exercise> findBySlug(String slug);

    /**
     * The library search. Every filter is optional: an empty string means "any".
     * Parameters are bound, never concatenated into the query (no SQL injection).
     */
    @Query("""
            select e from Exercise e
            where e.listed = true and (:q = '' or lower(e.name) like concat('%', :q, '%'))
              and (:muscle = '' or exists (
                    select 1 from Exercise e2 join e2.muscles l
                    where e2 = e and l.muscle.slug = :muscle))
              and (:equipment = '' or exists (
                    select 1 from Exercise e3 join e3.equipment eq
                    where e3 = e and eq.slug = :equipment))
            order by e.name
            """)
    Page<Exercise> search(@Param("q") String q,
                          @Param("muscle") String muscle,
                          @Param("equipment") String equipment,
                          Pageable pageable);

    /** Other exercises that train the same primary muscle. */
    @Query("""
            select distinct e from Exercise e join e.muscles l
            where e.listed = true and l.primary = true and l.muscle.id in :muscleIds and e.id <> :excludeId
            order by e.name
            """)
    List<Exercise> findSimilar(@Param("muscleIds") List<Long> muscleIds,
                               @Param("excludeId") Long excludeId,
                               Pageable pageable);

    @Query("select e.slug as slug, e.lastSyncedAt as lastSyncedAt from Exercise e where e.listed = true order by e.name")
    List<SitemapEntry> findSitemapEntries();

    interface SitemapEntry {
        String getSlug();
        java.time.Instant getLastSyncedAt();
    }
}
