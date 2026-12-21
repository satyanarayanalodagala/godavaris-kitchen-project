package com.godavariskitchen.dto.response;

import com.godavariskitchen.enums.Role;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
public class UserResponse {

    private Long id;

    private String firstName;

    private String lastName;

    private String email;

    private String mobileNumber;

    private String profilePictureUrl;

    private Role role;

    private Boolean active;
}