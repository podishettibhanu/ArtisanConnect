package com.artisanconnect.dto;

import java.math.BigDecimal;

public record CartItemDTO(
        Long id,
        Long productId,
        String productName,
        BigDecimal price,
        Integer quantity,
        String image,
        String artisanName,
        BigDecimal lineTotal
) {}
