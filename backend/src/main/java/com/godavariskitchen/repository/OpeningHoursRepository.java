package com.godavariskitchen.repository;

import java.time.DayOfWeek;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.godavariskitchen.entity.OpeningHoursSlot;

public interface OpeningHoursRepository extends JpaRepository<OpeningHoursSlot, Long> {

    Optional<OpeningHoursSlot> findByDayOfWeek(DayOfWeek dayOfWeek);

    List<OpeningHoursSlot> findAllByOrderByIdAsc();
}