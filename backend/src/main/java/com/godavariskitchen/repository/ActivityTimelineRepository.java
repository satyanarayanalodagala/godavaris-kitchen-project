package com.godavariskitchen.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.godavariskitchen.entity.ActivityTimeline;
import com.godavariskitchen.entity.User;

public interface ActivityTimelineRepository
        extends JpaRepository<ActivityTimeline, Long> {

    List<ActivityTimeline> findByUserOrderByCreatedAtDesc(
            User user
    );
}