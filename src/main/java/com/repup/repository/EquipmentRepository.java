package com.repup.repository;

import com.repup.domain.Equipment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EquipmentRepository extends JpaRepository<Equipment, Long> {
    Optional<Equipment> findByWgerId(int wgerId);
    List<Equipment> findAllByOrderByNameAsc();
}
