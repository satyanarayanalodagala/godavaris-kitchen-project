package com.godavariskitchen.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.godavariskitchen.entity.ChefProfile;

public interface ChefProfileRepository extends JpaRepository<ChefProfile, Long> {

    List<ChefProfile> findAllByOrderByDisplayOrderAscIdAsc();

    List<ChefProfile> findByActiveTrueOrderByDisplayOrderAscIdAsc();
}