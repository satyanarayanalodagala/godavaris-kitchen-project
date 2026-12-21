package com.godavariskitchen.dto.response;

import com.godavariskitchen.enums.CmsContentType;
import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CmsContentResponse {
    private Long id;
    private String slug;
    private String title;
    private String contentBody;
    private CmsContentType contentType;
    private boolean published;
    private String lastUpdatedBy;
    private LocalDateTime updatedAt;
}