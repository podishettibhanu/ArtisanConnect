package com.artisanconnect.dto;

import java.math.BigDecimal;
import java.util.List;

public record CartDTO(
        List<CartItemDTO> items,
        BigDecimal subtotal,
        BigDecimal shipping,
        BigDecimal total,
        int itemCount
) {}
