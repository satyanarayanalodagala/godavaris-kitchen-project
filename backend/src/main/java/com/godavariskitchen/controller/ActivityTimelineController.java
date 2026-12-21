package com.godavariskitchen.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.response.ActivityTimelineResponse;
import com.godavariskitchen.service.ActivityTimelineService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customer/activity-timeline")
@RequiredArgsConstructor
public class ActivityTimelineController {

    private final ActivityTimelineService activityTimelineService;

    // ==========================================
    // GET CUSTOMER ACTIVITY TIMELINE
    // ==========================================

    @GetMapping
    public ResponseEntity<List<ActivityTimelineResponse>> getActivityTimeline(
            Authentication authentication) {

        return ResponseEntity.ok(
                activityTimelineService.getActivityTimeline(
                        authentication.getName()
                )
        );
    }
}