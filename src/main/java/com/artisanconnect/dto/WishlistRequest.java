package com.artisanconnect.dto;

import jakarta.validation.constraints.NotNull;

public record WishlistRequest(@NotNull Long productId) {}
