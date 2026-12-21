package com.godavariskitchen.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.godavariskitchen.entity.Tagline;

public interface TaglineRepository
        extends JpaRepository<Tagline, Long> {

    Optional<Tagline> findByActiveTrue();
}