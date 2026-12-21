package com.godavariskitchen.dto.response;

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
public class CartIssueResponse {

    private Long menuItemId;
    private String menuItemName;
    private String issueType; // "INACTIVE", "UNAVAILABLE", "OUT_OF_STOCK"
    private String message;
}