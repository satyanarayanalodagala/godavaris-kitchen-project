package com.godavariskitchen.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AboutInfoUpdateRequest {

    private String aboutTitle;
    private String aboutStory;
    private String missionStatement;
    private String aboutImageUrl;
    private Integer establishedYear;
}