
package com.godavariskitchen.service;

import com.godavariskitchen.dto.request.CustomerTestimonialRequest;
import com.godavariskitchen.dto.response.CustomerTestimonialResponse;

import java.util.List;

public interface CustomerTestimonialService {

    CustomerTestimonialResponse createTestimonial(
            CustomerTestimonialRequest request);

    List<CustomerTestimonialResponse> getAllTestimonials();

    List<CustomerTestimonialResponse> getActiveTestimonials();

    CustomerTestimonialResponse getTestimonialById(Long id);

    CustomerTestimonialResponse updateTestimonial(
            Long id,
            CustomerTestimonialRequest request);

    void deleteTestimonial(Long id);
}
