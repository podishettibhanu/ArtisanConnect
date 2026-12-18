package com.artisanconnect.repository;

import com.artisanconnect.entity.Product;
import com.artisanconnect.entity.ProductStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByStatus(ProductStatus status);
    List<Product> findByArtisanId(Long artisanId);
    List<Product> findByCategoryId(Long categoryId);
}
