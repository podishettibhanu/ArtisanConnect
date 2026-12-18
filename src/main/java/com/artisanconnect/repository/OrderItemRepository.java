package com.artisanconnect.repository;

import com.artisanconnect.entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    List<OrderItem> findByOrderId(Long orderId);
    List<OrderItem> findByArtisanId(Long artisanId);
    List<OrderItem> findByProductId(Long productId);
}
