package com.artisanconnect.dto;

import java.math.BigDecimal;
import java.util.List;

public record OrderDTO(
        Long id,
        String orderNumber,
        String customerName,
        String phone,
        String address,
        String city,
        String state,
        String pincode,
        BigDecimal subtotal,
        BigDecimal shipping,
        BigDecimal total,
        String status,
        String date,
        List<OrderItemDTO> items,
        boolean canCancel
) {}
