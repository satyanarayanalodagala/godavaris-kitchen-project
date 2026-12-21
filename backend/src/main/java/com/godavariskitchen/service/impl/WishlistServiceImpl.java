package com.godavariskitchen.service.impl;

import com.godavariskitchen.dto.request.WishlistRequest;
import com.godavariskitchen.dto.response.WishlistResponse;
import com.godavariskitchen.entity.Menu;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.entity.Wishlist;
import com.godavariskitchen.repository.MenuRepository;
import com.godavariskitchen.repository.UserRepository;
import com.godavariskitchen.repository.WishlistRepository;
import com.godavariskitchen.service.WishlistService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class WishlistServiceImpl implements WishlistService {

    private final WishlistRepository wishlistRepository;
    private final UserRepository userRepository;
    private final MenuRepository menuRepository;

    // ==========================================
    // ADD TO WISHLIST
    // ==========================================

    @Override
    public WishlistResponse addToWishlist(
            String email,
            WishlistRequest request) {

        User user = findUser(email);

        Menu menu = menuRepository.findById(request.getMenuId())
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Menu item not found"
                        )
                );

        // ==========================================
        // MENU MUST BE ACTIVE
        // ==========================================

        if (!Boolean.TRUE.equals(menu.getActive())) {
            throw new IllegalArgumentException(
                    "Menu item is not active"
            );
        }

        // ==========================================
        // CHECK EXISTING WISHLIST ITEM
        // ==========================================

        return wishlistRepository
                .findByUserAndMenuId(user, menu.getId())
                .map(existingWishlist -> {

                    // ==========================================
                    // ALREADY ACTIVE
                    // ==========================================

                    if (Boolean.TRUE.equals(
                            existingWishlist.getActive())) {

                        throw new IllegalArgumentException(
                                "Menu item is already in wishlist"
                        );
                    }

                    // ==========================================
                    // REACTIVATE PREVIOUSLY REMOVED ITEM
                    // ==========================================

                    existingWishlist.setActive(true);
                    existingWishlist.setUpdatedAt(
                            LocalDateTime.now()
                    );

                    Wishlist restored =
                            wishlistRepository.save(
                                    existingWishlist
                            );

                    return WishlistResponse.fromEntity(
                            restored
                    );
                })
                .orElseGet(() -> {

                    // ==========================================
                    // CREATE NEW WISHLIST ITEM
                    // ==========================================

                    Wishlist wishlist = Wishlist.builder()
                            .user(user)
                            .menu(menu)
                            .active(true)
                            .createdAt(LocalDateTime.now())
                            .updatedAt(LocalDateTime.now())
                            .build();

                    Wishlist saved =
                            wishlistRepository.save(wishlist);

                    return WishlistResponse.fromEntity(saved);
                });
    }

    // ==========================================
    // GET CUSTOMER WISHLIST
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<WishlistResponse> getWishlist(
            String email) {

        User user = findUser(email);

        return wishlistRepository
                .findByUserAndActiveTrue(user)
                .stream()
                .map(WishlistResponse::fromEntity)
                .toList();
    }

    // ==========================================
    // REMOVE FROM WISHLIST
    // ==========================================

    @Override
    public void removeFromWishlist(
            String email,
            Long wishlistId) {

        User user = findUser(email);

        Wishlist wishlist =
                wishlistRepository
                        .findByIdAndUserAndActiveTrue(
                                wishlistId,
                                user
                        )
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Wishlist item not found"
                                )
                        );

        wishlist.setActive(false);
        wishlist.setUpdatedAt(
                LocalDateTime.now()
        );

        wishlistRepository.save(wishlist);
    }

    // ==========================================
    // FIND CUSTOMER
    // ==========================================

    private User findUser(String email) {

        return userRepository
                .findByEmail(email)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Customer not found"
                        )
                );
    }
}