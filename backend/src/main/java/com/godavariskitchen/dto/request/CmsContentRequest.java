package com.godavariskitchen.dto.request;

import com.godavariskitchen.enums.CmsContentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CmsContentRequest {

    @NotBlank(message = "Slug is required")
    @Size(max = 80)
    private String slug;

    @NotBlank(message = "Title is required")
    @Size(max = 150)
    private String title;

    @NotBlank(message = "Content body is required")
    private String contentBody;

    @NotNull(message = "Content type is required")
    private CmsContentType contentType;

    @Builder.Default
    private Boolean published = true;
}