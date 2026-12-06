package com.repup.repository;

import com.repup.domain.Program;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ProgramRepository extends JpaRepository<Program, Long> {
    /** Ownership is part of the query: a user can only ever load their own programme. */
    Optional<Program> findByUserIdAndActiveTrue(Long userId);

    Optional<Program> findByIdAndUserId(Long id, Long userId);

    /** An unfinished custom programme (not active, not archived). */
    Optional<Program> findFirstByUserIdAndActiveFalseAndArchivedAtIsNull(Long userId);
}
