package com.repup.repository;

import com.repup.domain.WorkoutSet;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WorkoutSetRepository extends JpaRepository<WorkoutSet, Long> {

    /** A set is only found if its workout belongs to this user. */
    Optional<WorkoutSet> findByIdAndSessionUserId(Long id, Long userId);

    /** All finished sets of one exercise for one user, oldest first (progress charts, PRs). */
    @Query("""
            select ws from WorkoutSet ws join ws.session s
            where s.user.id = :userId and ws.exercise.id = :exerciseId and s.finishedAt is not null
            order by s.startedAt, ws.setNumber
            """)
    List<WorkoutSet> findFinishedByUserAndExercise(@Param("userId") Long userId, @Param("exerciseId") Long exerciseId);
}
