package com.artisanconnect.dto;

import jakarta.validation.constraints.NotNull;

public record QuantityRequest(@NotNull Integer quantity) {}
