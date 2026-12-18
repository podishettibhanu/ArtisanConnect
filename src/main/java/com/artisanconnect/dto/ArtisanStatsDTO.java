package com.artisanconnect.dto;

import java.math.BigDecimal;

public record ArtisanStatsDTO(
        BigDecimal revenue,
        long pendingOrders,
        long productCount,
        BigDecimal rating
) {}
