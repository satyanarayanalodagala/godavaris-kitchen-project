
package com.godavariskitchen.security;

import java.util.Collection;
import java.util.List;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import com.godavariskitchen.entity.DeliveryPartner;
import com.godavariskitchen.entity.User;

public class CustomUserDetails implements UserDetails {

    private static final long serialVersionUID = 1L;

    private final User user;
    private final DeliveryPartner deliveryPartner;

    // Customer, Admin and Manager authentication
    public CustomUserDetails(User user) {
        this.user = user;
        this.deliveryPartner = null;
    }

    // Delivery partner authentication
    public CustomUserDetails(DeliveryPartner deliveryPartner) {
        this.user = null;
        this.deliveryPartner = deliveryPartner;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {

        if (deliveryPartner != null) {
            return List.of(
                new SimpleGrantedAuthority("ROLE_DELIVERY_PARTNER")
            );
        }

        return List.of(
            new SimpleGrantedAuthority("ROLE_" + user.getRole().name())
        );
    }

    @Override
    public String getPassword() {

        if (deliveryPartner != null) {
            return deliveryPartner.getPasswordHash();
        }

        return user.getPassword();
    }

    @Override
    public String getUsername() {

        if (deliveryPartner != null) {
            return deliveryPartner.getEmail();
        }

        return user.getEmail();
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {

        if (deliveryPartner != null) {
            return Boolean.TRUE.equals(deliveryPartner.getActive());
        }

        return user != null && Boolean.TRUE.equals(user.getActive());
    }

    // Existing getters
    public User getUser() {
        return user;
    }

    public DeliveryPartner getDeliveryPartner() {
        return deliveryPartner;
    }

    // New method: authenticated User database ID
    public Long getUserId() {

        if (user == null) {
            throw new IllegalStateException(
                "Authenticated account is not a User account"
            );
        }

        return user.getId();
    }

    // New method: authenticated DeliveryPartner database ID
    public Long getDeliveryPartnerId() {

        if (deliveryPartner == null) {
            throw new IllegalStateException(
                "Authenticated account is not a Delivery Partner"
            );
        }

        return deliveryPartner.getId();
    }
}
