
package com.godavariskitchen.dto.response;

import java.time.LocalDateTime;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class WhyChooseUsResponse {

    private Long id;

    private String title;

    private String description;

    private String icon;

    private Boolean active;

    private Integer displayOrder;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
