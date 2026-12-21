
package com.godavariskitchen.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.CartItem;

@Repository
public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    // Existing methods - Features #72 to #74
    List<CartItem> findByCartId(Long cartId);

    Optional<CartItem> findByCartIdAndMenuId(Long cartId, Long menuId);

    boolean existsByCartIdAndMenuId(Long cartId, Long menuId);

    // Feature #75 - Save for Later
    List<CartItem> findByCartIdAndSavedForLaterTrue(Long cartId);

    Optional<CartItem> findByIdAndCartId(Long id, Long cartId);
}
