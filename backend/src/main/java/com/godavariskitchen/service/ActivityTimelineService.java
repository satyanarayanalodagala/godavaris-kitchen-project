package com.godavariskitchen.service;

import java.util.List;

import com.godavariskitchen.dto.response.ActivityTimelineResponse;

public interface ActivityTimelineService {

    // ==========================================
    // GET CUSTOMER ACTIVITY TIMELINE
    // ==========================================

    List<ActivityTimelineResponse> getActivityTimeline(
            String email
    );

    // ==========================================
    // CREATE CUSTOMER ACTIVITY
    // ==========================================

    void createActivity(
            String email,
            String activityType,
            String description
    );
}