
package com.godavariskitchen.repository;

import com.godavariskitchen.entity.GalleryPreview;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GalleryPreviewRepository
        extends JpaRepository<GalleryPreview, Long> {

    List<GalleryPreview> findByActiveTrue();

    List<GalleryPreview> findByActiveTrueOrderByCreatedAtDesc();
}
