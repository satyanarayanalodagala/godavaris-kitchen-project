package com.godavariskitchen.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.godavariskitchen.entity.User;
import com.godavariskitchen.enums.Role;
import com.godavariskitchen.repository.UserRepository;

@Configuration
public class AdminDataInitializer {

    @Value("${admin.email}")
    private String adminEmail;

    @Value("${admin.password}")
    private String adminPassword;

    @Value("${admin.first-name}")
    private String adminFirstName;

    @Value("${admin.last-name}")
    private String adminLastName;

    @Value("${admin.mobile-number}")
    private String adminMobileNumber;

    @Bean
    CommandLineRunner createInitialAdmin(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        return args -> {

            User admin = userRepository.findByEmail(adminEmail)
                    .orElse(null);

            if (admin == null) {

                // ==========================================
                // CREATE INITIAL ADMIN
                // ==========================================

                admin = new User();

                admin.setFirstName(adminFirstName);
                admin.setLastName(adminLastName);
                admin.setEmail(adminEmail);
                admin.setMobileNumber(adminMobileNumber);
                admin.setRole(Role.ADMIN);
                admin.setActive(true);

                // Store password as BCrypt hash
                admin.setPassword(
                        passwordEncoder.encode(adminPassword)
                );

                userRepository.save(admin);

                System.out.println("========================================");
                System.out.println("INITIAL ADMIN CREATED");
                System.out.println("Admin Email: " + adminEmail);
                System.out.println("========================================");

            } else {

                // ==========================================
                // SYNCHRONIZE ADMIN DETAILS
                // ==========================================

                admin.setFirstName(adminFirstName);
                admin.setLastName(adminLastName);
                admin.setMobileNumber(adminMobileNumber);
                admin.setRole(Role.ADMIN);
                admin.setActive(true);

                /*
                 * Do NOT regenerate the password hash on every
                 * application startup.
                 *
                 * The existing BCrypt password remains unchanged.
                 */
                userRepository.save(admin);

                System.out.println("========================================");
                System.out.println("ADMIN ACCOUNT VERIFIED");
                System.out.println("Admin Email: " + adminEmail);
                System.out.println("========================================");
            }
        };
    }
}