
package com.godavariskitchen.service.impl;

import com.godavariskitchen.dto.request.CustomerTestimonialRequest;
import com.godavariskitchen.dto.response.CustomerTestimonialResponse;
import com.godavariskitchen.entity.CustomerTestimonial;
import com.godavariskitchen.exception.ResourceNotFoundException;
import com.godavariskitchen.repository.CustomerTestimonialRepository;
import com.godavariskitchen.service.CustomerTestimonialService;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CustomerTestimonialServiceImpl
        implements CustomerTestimonialService {

    private final CustomerTestimonialRepository testimonialRepository;

    public CustomerTestimonialServiceImpl(
            CustomerTestimonialRepository testimonialRepository) {
        this.testimonialRepository = testimonialRepository;
    }

    @Override
    public CustomerTestimonialResponse createTestimonial(
            CustomerTestimonialRequest request) {

        CustomerTestimonial testimonial = new CustomerTestimonial();

        testimonial.setCustomerName(request.getCustomerName());
        testimonial.setTestimonial(request.getTestimonial());
        testimonial.setRating(request.getRating());
        testimonial.setImageUrl(request.getImageUrl());

        testimonial.setActive(
                request.getActive() == null
                        ? true
                        : request.getActive()
        );

        CustomerTestimonial savedTestimonial =
                testimonialRepository.save(testimonial);

        return CustomerTestimonialResponse.fromEntity(savedTestimonial);
    }

    @Override
    public List<CustomerTestimonialResponse> getAllTestimonials() {
        return testimonialRepository.findAll()
                .stream()
                .map(CustomerTestimonialResponse::fromEntity)
                .toList();
    }

    @Override
    public List<CustomerTestimonialResponse> getActiveTestimonials() {
        return testimonialRepository
                .findByActiveTrueOrderByCreatedAtDesc()
                .stream()
                .map(CustomerTestimonialResponse::fromEntity)
                .toList();
    }

    @Override
    public CustomerTestimonialResponse getTestimonialById(Long id) {

        CustomerTestimonial testimonial = testimonialRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer Testimonial not found with ID: " + id
                ));

        return CustomerTestimonialResponse.fromEntity(testimonial);
    }

    @Override
    public CustomerTestimonialResponse updateTestimonial(
            Long id,
            CustomerTestimonialRequest request) {

        CustomerTestimonial testimonial = testimonialRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer Testimonial not found with ID: " + id
                ));

        testimonial.setCustomerName(request.getCustomerName());
        testimonial.setTestimonial(request.getTestimonial());
        testimonial.setRating(request.getRating());
        testimonial.setImageUrl(request.getImageUrl());

        if (request.getActive() != null) {
            testimonial.setActive(request.getActive());
        }

        CustomerTestimonial updatedTestimonial =
                testimonialRepository.save(testimonial);

        return CustomerTestimonialResponse.fromEntity(updatedTestimonial);
    }

    @Override
    public void deleteTestimonial(Long id) {

        CustomerTestimonial testimonial = testimonialRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Customer Testimonial not found with ID: " + id
                ));

        testimonialRepository.delete(testimonial);
    }
}
