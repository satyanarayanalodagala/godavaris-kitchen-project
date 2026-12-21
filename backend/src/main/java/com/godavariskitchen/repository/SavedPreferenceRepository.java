package com.godavariskitchen.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.SavedPreference;

@Repository
public interface SavedPreferenceRepository
        extends JpaRepository<SavedPreference, Long> {

    Optional<SavedPreference> findByCustomerId(Long customerId);

    boolean existsByCustomerId(Long customerId);

    void deleteByCustomerId(Long customerId);
}