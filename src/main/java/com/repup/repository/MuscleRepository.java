package com.repup.repository;

import com.repup.domain.Muscle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MuscleRepository extends JpaRepository<Muscle, Long> {
    Optional<Muscle> findByWgerId(int wgerId);
    List<Muscle> findAllByOrderByNameAsc();
}
