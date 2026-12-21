package com.godavariskitchen.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.godavariskitchen.entity.SocialMediaLink;

public interface SocialMediaLinkRepository extends JpaRepository<SocialMediaLink, Long> {

    List<SocialMediaLink> findAllByOrderByDisplayOrderAscIdAsc();

    List<SocialMediaLink> findByActiveTrueOrderByDisplayOrderAscIdAsc();
}