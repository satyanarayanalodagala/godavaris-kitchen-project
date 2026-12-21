package com.godavariskitchen.service;

import com.godavariskitchen.dto.request.TaglineRequest;
import com.godavariskitchen.dto.response.TaglineResponse;

public interface TaglineService {

    TaglineResponse createTagline(TaglineRequest request);

    TaglineResponse getActiveTagline();

    TaglineResponse getTaglineById(Long id);

    TaglineResponse updateTagline(Long id, TaglineRequest request);

    TaglineResponse activateTagline(Long id);

    TaglineResponse deactivateTagline(Long id);

    void deleteTagline(Long id);
}