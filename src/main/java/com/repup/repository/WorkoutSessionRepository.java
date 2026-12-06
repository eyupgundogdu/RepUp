package com.repup.repository;

import com.repup.domain.WorkoutSession;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface WorkoutSessionRepository extends JpaRepository<WorkoutSession, Long> {

    /** Ownership is part of every lookup: another user's id simply finds nothing. */
    Optional<WorkoutSession> findByIdAndUserId(Long id, Long userId);

    Optional<WorkoutSession> findFirstByUserIdAndFinishedAtIsNullOrderByStartedAtDesc(Long userId);

    List<WorkoutSession> findByUserIdAndFinishedAtIsNotNullOrderByStartedAtDesc(Long userId, Pageable pageable);

    org.springframework.data.domain.Page<WorkoutSession> findByUserIdAndFinishedAtIsNotNull(Long userId, Pageable pageable);

    long countByUserIdAndFinishedAtIsNotNullAndStartedAtAfter(Long userId, Instant after);

    /** Finished sessions of this user that contain the exercise, newest first (for "Previous" and suggestions). */
    @Query("""
            select distinct s from WorkoutSession s join s.sets ws
            where s.user.id = :userId and s.finishedAt is not null and ws.exercise.id = :exerciseId
              and s.id <> :excludeId
            order by s.startedAt desc
            """)
    List<WorkoutSession> findRecentWithExercise(@Param("userId") Long userId,
                                                @Param("exerciseId") Long exerciseId,
                                                @Param("excludeId") Long excludeId,
                                                Pageable pageable);
}
