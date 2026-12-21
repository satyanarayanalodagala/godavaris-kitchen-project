package com.godavariskitchen.mapper;

import org.springframework.stereotype.Component;

import com.godavariskitchen.dto.response.WhyChooseUsResponse;
import com.godavariskitchen.entity.WhyChooseUs;

@Component
public class WhyChooseUsMapper implements BaseMapper<WhyChooseUs, WhyChooseUsResponse> {

    @Override
    public WhyChooseUsResponse toResponse(WhyChooseUs entity) {
        if (entity == null) {
            return null;
        }
        return WhyChooseUsResponse.builder()
                .id(entity.getId())
                .title(entity.getTitle())
                .description(entity.getDescription())
                .icon(entity.getIcon())
                .displayOrder(entity.getDisplayOrder())
                .active(entity.getActive())
                .build();
    }
}