
package com.godavariskitchen;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class GodavarisKitchenBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(
                GodavarisKitchenBackendApplication.class,
                args
        );
    }
}
