package com.godavariskitchen.service.impl;

import com.godavariskitchen.dto.request.FavouriteFoodRequest;
import com.godavariskitchen.dto.response.FavouriteFoodResponse;
import com.godavariskitchen.entity.FavouriteFood;
import com.godavariskitchen.entity.Menu;
import com.godavariskitchen.entity.User;
import com.godavariskitchen.repository.FavouriteFoodRepository;
import com.godavariskitchen.repository.MenuRepository;
import com.godavariskitchen.repository.UserRepository;
import com.godavariskitchen.service.ActivityTimelineService;
import com.godavariskitchen.service.FavouriteFoodService;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class FavouriteFoodServiceImpl
        implements FavouriteFoodService {

    private final FavouriteFoodRepository favouriteFoodRepository;

    private final UserRepository userRepository;

    private final MenuRepository menuRepository;

    private final ActivityTimelineService activityTimelineService;


    // ==========================================
    // ADD TO FAVOURITE FOODS
    // ==========================================

    @Override
    public FavouriteFoodResponse addToFavourites(
            String email,
            FavouriteFoodRequest request) {

        User user = findUser(email);

        Menu menu = menuRepository.findById(
                request.getMenuId()
        ).orElseThrow(() ->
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
        // CHECK EXISTING FAVOURITE
        // ==========================================

        return favouriteFoodRepository
                .findByUserAndMenuId(
                        user,
                        menu.getId()
                )
                .map(existingFavourite -> {

                    // ==========================================
                    // ALREADY ACTIVE
                    // ==========================================

                    if (Boolean.TRUE.equals(
                            existingFavourite.getActive())) {

                        throw new IllegalArgumentException(
                                "Menu item is already in favourites"
                        );
                    }


                    // ==========================================
                    // REACTIVATE PREVIOUSLY REMOVED ITEM
                    // ==========================================

                    existingFavourite.setActive(true);

                    existingFavourite.setUpdatedAt(
                            LocalDateTime.now()
                    );

                    FavouriteFood restored =
                            favouriteFoodRepository.save(
                                    existingFavourite
                            );


                    // ==========================================
                    // CREATE ACTIVITY
                    // ==========================================

                    activityTimelineService.createActivity(
                            email,
                            "FAVOURITE_ADDED",
                            "Added "
                                    + menu.getName()
                                    + " to favourites"
                    );


                    return FavouriteFoodResponse.fromEntity(
                            restored
                    );
                })
                .orElseGet(() -> {

                    // ==========================================
                    // CREATE NEW FAVOURITE
                    // ==========================================

                    FavouriteFood favouriteFood =
                            FavouriteFood.builder()
                                    .user(user)
                                    .menu(menu)
                                    .active(true)
                                    .createdAt(
                                            LocalDateTime.now()
                                    )
                                    .updatedAt(
                                            LocalDateTime.now()
                                    )
                                    .build();


                    FavouriteFood saved =
                            favouriteFoodRepository.save(
                                    favouriteFood
                            );


                    // ==========================================
                    // CREATE ACTIVITY
                    // ==========================================

                    activityTimelineService.createActivity(
                            email,
                            "FAVOURITE_ADDED",
                            "Added "
                                    + menu.getName()
                                    + " to favourites"
                    );


                    return FavouriteFoodResponse.fromEntity(
                            saved
                    );
                });
    }


    // ==========================================
    // GET CUSTOMER FAVOURITE FOODS
    // ==========================================

    @Override
    @Transactional(readOnly = true)
    public List<FavouriteFoodResponse> getFavourites(
            String email) {

        User user = findUser(email);

        return favouriteFoodRepository
                .findByUserAndActiveTrue(user)
                .stream()
                .map(FavouriteFoodResponse::fromEntity)
                .toList();
    }


    // ==========================================
    // REMOVE FROM FAVOURITE FOODS
    // ==========================================

    @Override
    public void removeFromFavourites(
            String email,
            Long favouriteFoodId) {

        User user = findUser(email);

        FavouriteFood favouriteFood =
                favouriteFoodRepository
                        .findByIdAndUserAndActiveTrue(
                                favouriteFoodId,
                                user
                        )
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Favourite food not found"
                                )
                        );


        // ==========================================
        // GET MENU NAME BEFORE SOFT DELETE
        // ==========================================

        String menuName =
                favouriteFood.getMenu().getName();


        // ==========================================
        // SOFT DELETE
        // ==========================================

        favouriteFood.setActive(false);

        favouriteFood.setUpdatedAt(
                LocalDateTime.now()
        );

        favouriteFoodRepository.save(
                favouriteFood
        );


        // ==========================================
        // CREATE REMOVAL ACTIVITY
        // ==========================================

        activityTimelineService.createActivity(
                email,
                "FAVOURITE_REMOVED",
                "Removed "
                        + menuName
                        + " from favourites"
        );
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