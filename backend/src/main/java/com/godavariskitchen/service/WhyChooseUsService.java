
package com.godavariskitchen.service;

import java.util.List;

import com.godavariskitchen.dto.request.WhyChooseUsRequest;
import com.godavariskitchen.dto.response.WhyChooseUsResponse;

public interface WhyChooseUsService {

    WhyChooseUsResponse createWhyChooseUs(
            WhyChooseUsRequest request);

    WhyChooseUsResponse updateWhyChooseUs(
            Long id,
            WhyChooseUsRequest request);

    WhyChooseUsResponse getWhyChooseUsById(Long id);

    List<WhyChooseUsResponse> getAllWhyChooseUs();

    List<WhyChooseUsResponse> getActiveWhyChooseUs();

    void deleteWhyChooseUs(Long id);
}
