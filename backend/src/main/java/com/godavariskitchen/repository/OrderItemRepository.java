package com.godavariskitchen.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.godavariskitchen.entity.OrderItem;
import com.godavariskitchen.enums.MenuCategory;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    interface FirstItemImage {
        Long getOrderId();
        Long getMenuId();
        String getItemName();
        String getMenuName();
        MenuCategory getCategory();
        String getImageUrl();
    }

    // Select exactly the earliest persisted line item per order in a single query.
    // Never substitute the second dish just because the first one's image is null.
    @Query("""
            select item.order.id as orderId, menu.id as menuId,
                   item.itemName as itemName, menu.name as menuName,
                   menu.category as category, menu.imageUrl as imageUrl
            from OrderItem item
            left join item.menu menu
            where item.order.customerId = :customerId
              and item.order.id in :orderIds
              and item.id = (
                  select min(firstItem.id) from OrderItem firstItem
                  where firstItem.order.id = item.order.id
              )
            """)
    List<FirstItemImage> findFirstItemImages(
            @Param("customerId") Long customerId,
            @Param("orderIds") Collection<Long> orderIds);
}