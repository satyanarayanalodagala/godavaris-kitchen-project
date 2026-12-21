package com.godavariskitchen.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.InventoryItem;

@Repository
public interface InventoryItemRepository extends JpaRepository<InventoryItem, Long> {

    Optional<InventoryItem> findByItemNameIgnoreCase(String itemName);

    @Query("SELECT i FROM InventoryItem i WHERE i.currentQuantity <= i.reorderLevel ORDER BY i.currentQuantity ASC")
    List<InventoryItem> findLowStockItems();
}