package com.godavariskitchen.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.openai.client.OpenAIClient;
import com.openai.client.okhttp.OpenAIOkHttpClient;

/**
 * OpenAI client bean.
 *
 * IMPORTANT: this bean must NEVER fail application startup.
 * The previous version used OpenAIOkHttpClient.fromEnv(), which throws
 * when OPENAI_API_KEY is missing — that would crash the whole backend
 * on Railway if the key is not set. Instead we always build a client;
 * AiServiceImpl checks whether a real key is configured and falls back
 * to the built-in database assistant when it is not.
 */
@Configuration
public class OpenAIConfig {

    private static final Logger log = LoggerFactory.getLogger(OpenAIConfig.class);

    @Value("${openai.api.key:}")
    private String apiKey;

    @Bean
    public OpenAIClient openAIClient() {

        boolean configured = apiKey != null && !apiKey.isBlank();

        if (!configured) {
            log.warn("OPENAI_API_KEY is not configured — AI assistant will use the built-in database fallback.");
        }

        return OpenAIOkHttpClient.builder()
                .apiKey(configured ? apiKey.trim() : "not-configured")
                .build();
    }
}
