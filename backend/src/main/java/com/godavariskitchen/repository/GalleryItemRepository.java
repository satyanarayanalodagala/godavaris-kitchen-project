package com.godavariskitchen.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.godavariskitchen.entity.GalleryItem;
import com.godavariskitchen.enums.GalleryCategory;

public interface GalleryItemRepository extends JpaRepository<GalleryItem, Long> {

    List<GalleryItem> findAllByOrderByDisplayOrderAscIdAsc();

    List<GalleryItem> findByActiveTrueOrderByDisplayOrderAscIdAsc();

    List<GalleryItem> findByActiveTrueAndCategoryOrderByDisplayOrderAscIdAsc(GalleryCategory category);
}