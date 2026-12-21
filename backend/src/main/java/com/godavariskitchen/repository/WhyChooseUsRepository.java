
package com.godavariskitchen.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.WhyChooseUs;

@Repository
public interface WhyChooseUsRepository
        extends JpaRepository<WhyChooseUs, Long> {

    List<WhyChooseUs> findByActiveTrueOrderByDisplayOrderAsc();

    List<WhyChooseUs> findAllByOrderByDisplayOrderAsc();
}
