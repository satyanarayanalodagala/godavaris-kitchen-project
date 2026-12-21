package com.godavariskitchen.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.godavariskitchen.dto.request.SavedPreferenceRequest;
import com.godavariskitchen.dto.response.SavedPreferenceResponse;
import com.godavariskitchen.security.CustomUserDetails;
import com.godavariskitchen.service.SavedPreferenceService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/customer/saved-preferences")
@RequiredArgsConstructor
public class SavedPreferenceController {

    private final SavedPreferenceService savedPreferenceService;

    // ==========================================
    // GET SAVED PREFERENCES
    // ==========================================

    @GetMapping
    public ResponseEntity<SavedPreferenceResponse>
            getPreferences(
                    Authentication authentication) {

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        Long customerId =
                userDetails.getUser().getId();

        SavedPreferenceResponse response =
                savedPreferenceService
                        .getPreferences(customerId);

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // CREATE SAVED PREFERENCES
    // ==========================================

    @PostMapping
    public ResponseEntity<SavedPreferenceResponse>
            savePreferences(
                    Authentication authentication,
                    @RequestBody
                    SavedPreferenceRequest request) {

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        Long customerId =
                userDetails.getUser().getId();

        SavedPreferenceResponse response =
                savedPreferenceService
                        .savePreferences(
                                customerId,
                                request
                        );

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // UPDATE SAVED PREFERENCES
    // ==========================================

    @PutMapping
    public ResponseEntity<SavedPreferenceResponse>
            updatePreferences(
                    Authentication authentication,
                    @RequestBody
                    SavedPreferenceRequest request) {

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        Long customerId =
                userDetails.getUser().getId();

        SavedPreferenceResponse response =
                savedPreferenceService
                        .updatePreferences(
                                customerId,
                                request
                        );

        return ResponseEntity.ok(response);
    }

    // ==========================================
    // DELETE SAVED PREFERENCES
    // ==========================================

    @DeleteMapping
    public ResponseEntity<Void>
            deletePreferences(
                    Authentication authentication) {

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        Long customerId =
                userDetails.getUser().getId();

        savedPreferenceService
                .deletePreferences(customerId);

        return ResponseEntity.noContent().build();
    }
}