package com.godavariskitchen.dto.response;

import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AboutInfoResponse {

    private String restaurantName;
    private String aboutTitle;
    private String aboutStory;
    private String missionStatement;
    private String aboutImageUrl;
    private Integer establishedYear;
    private Instant updatedAt;
}