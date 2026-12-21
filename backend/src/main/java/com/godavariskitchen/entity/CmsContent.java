package com.godavariskitchen.entity;

import com.godavariskitchen.enums.CmsContentType;
import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "cms_contents")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CmsContent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String slug;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String contentBody;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private CmsContentType contentType;

    @Builder.Default
    @Column(nullable = false)
    private boolean published = true;

    @Column(length = 120)
    private String lastUpdatedBy;

    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}