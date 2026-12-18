package com.artisanconnect.dto;

import java.math.BigDecimal;
import java.util.List;

public record ProductDTO(
        Long id,
        String name,
        String category,
        Long categoryId,
        BigDecimal price,
        Integer stock,
        BigDecimal rating,
        boolean featured,
        String status,
        String image,
        List<ProductImageDTO> images,
        Long artisanId,
        String artisanName,
        String artisanStudio,
        String location,
        String description,
        long reviewCount
) {}
