package com.artisanconnect.dto;

import jakarta.validation.constraints.NotBlank;

public record AddressRequest(
        @NotBlank String fullName,
        String phone,
        String addressLine,
        String city,
        String state,
        String pincode,
        boolean isDefault
) {}
