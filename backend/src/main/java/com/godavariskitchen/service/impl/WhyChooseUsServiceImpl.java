
package com.godavariskitchen.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.godavariskitchen.dto.request.WhyChooseUsRequest;
import com.godavariskitchen.dto.response.WhyChooseUsResponse;
import com.godavariskitchen.entity.WhyChooseUs;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.WhyChooseUsRepository;
import com.godavariskitchen.service.WhyChooseUsService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
@Transactional
public class WhyChooseUsServiceImpl implements WhyChooseUsService {

    private final WhyChooseUsRepository whyChooseUsRepository;

    @Override
    public WhyChooseUsResponse createWhyChooseUs(
            WhyChooseUsRequest request) {

        WhyChooseUs entity = new WhyChooseUs();
        applyRequest(entity, request);

        WhyChooseUs saved = whyChooseUsRepository.save(entity);

        return mapToResponse(saved);
    }

    @Override
    public WhyChooseUsResponse updateWhyChooseUs(
            Long id,
            WhyChooseUsRequest request) {

        WhyChooseUs entity = findEntityById(id);
        applyRequest(entity, request);

        WhyChooseUs updated = whyChooseUsRepository.save(entity);

        return mapToResponse(updated);
    }

    @Override
    @Transactional(readOnly = true)
    public WhyChooseUsResponse getWhyChooseUsById(Long id) {
        return mapToResponse(findEntityById(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<WhyChooseUsResponse> getAllWhyChooseUs() {
        return whyChooseUsRepository
                .findAllByOrderByDisplayOrderAsc()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<WhyChooseUsResponse> getActiveWhyChooseUs() {
        return whyChooseUsRepository
                .findByActiveTrueOrderByDisplayOrderAsc()
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    @Override
    public void deleteWhyChooseUs(Long id) {
        WhyChooseUs entity = findEntityById(id);
        whyChooseUsRepository.delete(entity);
    }

    private WhyChooseUs findEntityById(Long id) {
        return whyChooseUsRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Why Choose Us entry not found with id: " + id));
    }

    private void applyRequest(
            WhyChooseUs entity,
            WhyChooseUsRequest request) {

        entity.setTitle(request.getTitle());
        entity.setDescription(request.getDescription());
        entity.setIcon(request.getIcon());
        entity.setActive(request.getActive());
        entity.setDisplayOrder(request.getDisplayOrder());
    }

    private WhyChooseUsResponse mapToResponse(WhyChooseUs entity) {
        return WhyChooseUsResponse.builder()
                .id(entity.getId())
                .title(entity.getTitle())
                .description(entity.getDescription())
                .icon(entity.getIcon())
                .active(entity.getActive())
                .displayOrder(entity.getDisplayOrder())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
