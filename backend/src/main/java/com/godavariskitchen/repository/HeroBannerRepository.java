package com.godavariskitchen.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.godavariskitchen.entity.HeroBanner;

public interface HeroBannerRepository
        extends JpaRepository<HeroBanner, Long> {

    List<HeroBanner> findByActiveTrueOrderByDisplayOrderAsc();

    List<HeroBanner> findAllByOrderByDisplayOrderAsc();
}