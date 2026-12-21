package com.godavariskitchen.service;

import com.godavariskitchen.dto.request.AiChatRequest;
import com.godavariskitchen.dto.response.AiChatResponse;

public interface AiService {

    AiChatResponse chat(
            String email,
            AiChatRequest request
    );

}