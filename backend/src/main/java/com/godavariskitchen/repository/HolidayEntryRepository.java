package com.godavariskitchen.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.godavariskitchen.entity.HolidayEntry;

public interface HolidayEntryRepository extends JpaRepository<HolidayEntry, Long> {

    List<HolidayEntry> findAllByOrderByHolidayDateAscIdAsc();

    List<HolidayEntry> findByActiveTrueAndHolidayDateGreaterThanEqualOrderByHolidayDateAsc(LocalDate fromDate);
}