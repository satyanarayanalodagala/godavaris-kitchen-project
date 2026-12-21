
package com.godavariskitchen.controller;

import com.godavariskitchen.dto.request.CustomerTestimonialRequest;
import com.godavariskitchen.dto.response.CustomerTestimonialResponse;
import com.godavariskitchen.service.CustomerTestimonialService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/customer-testimonials")
public class CustomerTestimonialController {

    private final CustomerTestimonialService testimonialService;

    public CustomerTestimonialController(
            CustomerTestimonialService testimonialService) {
        this.testimonialService = testimonialService;
    }

    // Public: retrieve active testimonials
    @GetMapping("/active")
    public ResponseEntity<List<CustomerTestimonialResponse>>
            getActiveTestimonials() {

        return ResponseEntity.ok(
                testimonialService.getActiveTestimonials()
        );
    }

    // Admin: retrieve all testimonials
    @GetMapping
    public ResponseEntity<List<CustomerTestimonialResponse>>
            getAllTestimonials() {

        return ResponseEntity.ok(
                testimonialService.getAllTestimonials()
        );
    }

    // Admin: retrieve a testimonial by ID
    @GetMapping("/{id}")
    public ResponseEntity<CustomerTestimonialResponse>
            getTestimonialById(@PathVariable Long id) {

        return ResponseEntity.ok(
                testimonialService.getTestimonialById(id)
        );
    }

    // Admin: create a testimonial
    @PostMapping
    public ResponseEntity<CustomerTestimonialResponse>
            createTestimonial(
                    @Valid @RequestBody CustomerTestimonialRequest request) {

        CustomerTestimonialResponse response =
                testimonialService.createTestimonial(request);

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Admin: update a testimonial
    @PutMapping("/{id}")
    public ResponseEntity<CustomerTestimonialResponse>
            updateTestimonial(
                    @PathVariable Long id,
                    @Valid @RequestBody CustomerTestimonialRequest request) {

        return ResponseEntity.ok(
                testimonialService.updateTestimonial(id, request)
        );
    }

    // Admin: delete a testimonial
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTestimonial(
            @PathVariable Long id) {

        testimonialService.deleteTestimonial(id);

        return ResponseEntity.noContent().build();
    }
}
