
package com.godavariskitchen.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {

        // Customer profile pictures
        registry.addResourceHandler(
                "/uploads/profile-pictures/**"
        ).addResourceLocations(
                "file:uploads/profile-pictures/"
        );

        // Menu and restaurant review images
        registry.addResourceHandler(
                "/uploads/review-images/**"
        ).addResourceLocations(
                "file:uploads/review-images/"
        );
    }
}
