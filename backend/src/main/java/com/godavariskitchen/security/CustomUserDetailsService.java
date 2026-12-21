package com.godavariskitchen.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import com.godavariskitchen.repository.DeliveryPartnerRepository;
import com.godavariskitchen.repository.UserRepository;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;
    private final DeliveryPartnerRepository deliveryPartnerRepository;

    public CustomUserDetailsService(
            UserRepository userRepository,
            DeliveryPartnerRepository deliveryPartnerRepository) {

        this.userRepository = userRepository;
        this.deliveryPartnerRepository = deliveryPartnerRepository;
    }

    @Override
    public UserDetails loadUserByUsername(
            String email)
            throws UsernameNotFoundException {

        String normalizedEmail =
                email.trim().toLowerCase();

        return userRepository.findByEmail(normalizedEmail)
                .map(CustomUserDetails::new)
                .orElseGet(() -> deliveryPartnerRepository.findByEmailIgnoreCase(normalizedEmail)
                        .map(CustomUserDetails::new)
                        .orElseThrow(() ->
                                new UsernameNotFoundException(
                                        "User not found")));
    }
}