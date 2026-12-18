package com.artisanconnect.dto;

import jakarta.validation.constraints.NotBlank;

public record OrderRequest(
        @NotBlank String customerName,
        String phone,
        @NotBlank String address
) {}
