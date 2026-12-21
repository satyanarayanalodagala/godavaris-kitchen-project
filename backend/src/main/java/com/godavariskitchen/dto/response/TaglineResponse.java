package com.godavariskitchen.dto.response;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaglineResponse {

    private Long id;

    private String text;

    private Boolean active;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}