
package com.godavariskitchen.repository;

import com.godavariskitchen.entity.CustomerTestimonial;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CustomerTestimonialRepository
        extends JpaRepository<CustomerTestimonial, Long> {

    List<CustomerTestimonial> findByActiveTrue();

    List<CustomerTestimonial> findByActiveTrueOrderByCreatedAtDesc();
}
