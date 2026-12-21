package com.godavariskitchen.service.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.request.TaglineRequest;
import com.godavariskitchen.dto.response.TaglineResponse;
import com.godavariskitchen.entity.Tagline;
import com.godavariskitchen.exception.DuplicateResourceException;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.TaglineRepository;
import com.godavariskitchen.service.TaglineService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class TaglineServiceImpl implements TaglineService {

    private final TaglineRepository taglineRepository;

    // ==========================================
    // CREATE
    // ==========================================

    @Override
    public TaglineResponse createTagline(TaglineRequest request) {

        if (Boolean.TRUE.equals(request.getActive())) {

            List<Tagline> activeTaglines =
                    taglineRepository.findAll()
                            .stream()
                            .filter(tagline ->
                                    Boolean.TRUE.equals(
                                            tagline.getActive()))
                            .toList();

            if (!activeTaglines.isEmpty()) {
                throw new DuplicateResourceException(
                        "An active tagline already exists");
            }
        }

        Tagline tagline = Tagline.builder()
                .text(request.getText())
                .active(
                        request.getActive() == null
                                ? true
                                : request.getActive())
                .build();

        Tagline savedTagline =
                taglineRepository.save(tagline);

        taglineRepository.flush();

        return mapToResponse(savedTagline);
    }

    // ==========================================
    // GET ACTIVE TAGLINE
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public TaglineResponse getActiveTagline() {

        Tagline tagline =
                taglineRepository.findByActiveTrue()
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Active tagline not found"));

        return mapToResponse(tagline);
    }

    // ==========================================
    // GET BY ID
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public TaglineResponse getTaglineById(Long id) {

        Tagline tagline =
                taglineRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Tagline not found"));

        return mapToResponse(tagline);
    }

    // ==========================================
    // UPDATE
    // ==========================================

    @Override
    public TaglineResponse updateTagline(
            Long id,
            TaglineRequest request) {

        Tagline tagline =
                taglineRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Tagline not found"));

        // ------------------------------------------
        // UPDATE TEXT
        // ------------------------------------------

        if (request.getText() != null) {
            tagline.setText(request.getText());
        }

        // ------------------------------------------
        // UPDATE ACTIVE STATUS
        // ------------------------------------------

        if (request.getActive() != null) {

            if (Boolean.TRUE.equals(request.getActive())
                    && !Boolean.TRUE.equals(tagline.getActive())) {

                Tagline activeTagline =
                        taglineRepository.findByActiveTrue()
                                .orElse(null);

                if (activeTagline != null
                        && !activeTagline.getId().equals(id)) {

                    throw new DuplicateResourceException(
                            "Another active tagline already exists");
                }
            }

            tagline.setActive(request.getActive());
        }

        // ------------------------------------------
        // UPDATE TIMESTAMP
        // ------------------------------------------

        tagline.setUpdatedAt(LocalDateTime.now());

        // ------------------------------------------
        // SAVE
        // ------------------------------------------

        Tagline updatedTagline =
                taglineRepository.save(tagline);

        taglineRepository.flush();

        return mapToResponse(updatedTagline);
    }

    // ==========================================
    // ACTIVATE
    // ==========================================

    @Override
    public TaglineResponse activateTagline(Long id) {

        Tagline tagline =
                taglineRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Tagline not found"));

        Tagline activeTagline =
                taglineRepository.findByActiveTrue()
                        .orElse(null);

        if (activeTagline != null
                && !activeTagline.getId().equals(id)) {

            throw new DuplicateResourceException(
                    "Another active tagline already exists");
        }

        tagline.setActive(true);

        // Update timestamp
        tagline.setUpdatedAt(LocalDateTime.now());

        Tagline updatedTagline =
                taglineRepository.save(tagline);

        taglineRepository.flush();

        return mapToResponse(updatedTagline);
    }

    // ==========================================
    // DEACTIVATE
    // ==========================================

    @Override
    public TaglineResponse deactivateTagline(Long id) {

        Tagline tagline =
                taglineRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Tagline not found"));

        if (!Boolean.TRUE.equals(tagline.getActive())) {
            throw new DuplicateResourceException(
                    "Tagline is already deactivated");
        }

        tagline.setActive(false);

        // Update timestamp
        tagline.setUpdatedAt(LocalDateTime.now());

        Tagline updatedTagline =
                taglineRepository.save(tagline);

        taglineRepository.flush();

        return mapToResponse(updatedTagline);
    }

    // ==========================================
    // DELETE
    // ==========================================

    @Override
    public void deleteTagline(Long id) {

        Tagline tagline =
                taglineRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Tagline not found"));

        taglineRepository.delete(tagline);

        taglineRepository.flush();
    }

    // ==========================================
    // ENTITY → RESPONSE DTO
    // ==========================================

    private TaglineResponse mapToResponse(
            Tagline tagline) {

        return TaglineResponse.builder()
                .id(tagline.getId())
                .text(tagline.getText())
                .active(tagline.getActive())
                .createdAt(tagline.getCreatedAt())
                .updatedAt(tagline.getUpdatedAt())
                .build();
    }
}