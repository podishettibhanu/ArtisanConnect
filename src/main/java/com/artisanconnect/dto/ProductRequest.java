package com.artisanconnect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank String name,
        @NotBlank String category,
        @NotNull BigDecimal price,
        String image,
        String description,
        @PositiveOrZero Integer stock,
        Boolean featured
) {}
