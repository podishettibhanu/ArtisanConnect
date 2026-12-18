package com.artisanconnect.dto;

import java.math.BigDecimal;
import java.util.List;

public record AdminDashboardDTO(
        long totalCustomers,
        long totalArtisans,
        long totalProducts,
        long totalOrders,
        BigDecimal totalSales,
        long pendingOrders,
        List<MonthlySalesDTO> monthlySales,
        List<OrderDTO> recentOrders,
        List<ActivityDTO> activity
) {}
