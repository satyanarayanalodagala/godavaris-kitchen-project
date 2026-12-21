package com.godavariskitchen.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.godavariskitchen.entity.HomepageBanner;

public interface HomepageBannerRepository extends JpaRepository<HomepageBanner, Long> {

    List<HomepageBanner> findAllByOrderByDisplayOrderAscIdAsc();

    List<HomepageBanner> findByActiveTrueOrderByDisplayOrderAscIdAsc();
}