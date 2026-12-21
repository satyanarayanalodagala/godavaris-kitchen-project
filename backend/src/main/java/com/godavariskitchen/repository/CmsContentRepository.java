package com.godavariskitchen.repository;

import com.godavariskitchen.entity.CmsContent;
import com.godavariskitchen.enums.CmsContentType;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CmsContentRepository extends JpaRepository<CmsContent, Long> {
    Optional<CmsContent> findBySlugIgnoreCase(String slug);
    List<CmsContent> findByPublishedTrue();
    List<CmsContent> findByContentType(CmsContentType contentType);
}