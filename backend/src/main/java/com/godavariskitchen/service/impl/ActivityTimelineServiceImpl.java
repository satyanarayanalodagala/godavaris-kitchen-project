package com.godavariskitchen.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.response.ActivityTimelineResponse;
import com.godavariskitchen.entity.ActivityTimeline;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.repository.ActivityTimelineRepository;
import com.godavariskitchen.repository.UserRepository;
import com.godavariskitchen.service.ActivityTimelineService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ActivityTimelineServiceImpl
        implements ActivityTimelineService {

    private final ActivityTimelineRepository activityTimelineRepository;

    private final UserRepository userRepository;

    // ==========================================
    // GET CUSTOMER ACTIVITY TIMELINE
    // ==========================================

    @Override
    public List<ActivityTimelineResponse> getActivityTimeline(
            String email) {

        User customer =
                userRepository.findByEmail(email)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Customer not found"
                                )
                        );

        return activityTimelineRepository
                .findByUserOrderByCreatedAtDesc(customer)
                .stream()
                .map(ActivityTimelineResponse::fromEntity)
                .toList();
    }

    // ==========================================
    // CREATE CUSTOMER ACTIVITY
    // ==========================================

    @Override
    @Transactional
    public void createActivity(
            String email,
            String activityType,
            String description) {

        User customer =
                userRepository.findByEmail(email)
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Customer not found"
                                )
                        );

        ActivityTimeline activity =
                ActivityTimeline.builder()
                        .user(customer)
                        .activityType(activityType)
                        .description(description)
                        .createdAt(LocalDateTime.now())
                        .build();

        activityTimelineRepository.save(activity);
    }
}