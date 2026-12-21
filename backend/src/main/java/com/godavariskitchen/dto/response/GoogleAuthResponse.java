
package com.godavariskitchen.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GoogleAuthResponse {

    private boolean registrationRequired;

    private String email;

    private String firstName;

    private String lastName;

    private String profilePictureUrl;

    private LoginResponse loginResponse;
}
