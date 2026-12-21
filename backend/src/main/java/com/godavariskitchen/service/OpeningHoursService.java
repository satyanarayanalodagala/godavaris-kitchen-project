
package com.godavariskitchen.service;

import com.godavariskitchen.dto.request.OpeningHoursRequest;
import com.godavariskitchen.dto.response.OpeningHoursResponse;

import java.util.List;

public interface OpeningHoursService {

    OpeningHoursResponse createOpeningHours(OpeningHoursRequest request);

    List<OpeningHoursResponse> getAllOpeningHours();

    List<OpeningHoursResponse> getActiveOpeningHours();

    OpeningHoursResponse getOpeningHoursById(Long id);

    OpeningHoursResponse updateOpeningHours(
            Long id,
            OpeningHoursRequest request
    );

    void deleteOpeningHours(Long id);
}
