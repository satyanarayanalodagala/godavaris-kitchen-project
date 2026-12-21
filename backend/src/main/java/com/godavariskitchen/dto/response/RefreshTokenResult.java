package com.godavariskitchen.dto.response;

import com.godavariskitchen.entity.UserSession;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class RefreshTokenResult {

    private final UserSession session;

    private final String refreshToken;
}