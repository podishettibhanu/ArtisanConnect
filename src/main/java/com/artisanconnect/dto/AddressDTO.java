package com.artisanconnect.dto;

public record AddressDTO(
        Long id,
        String fullName,
        String phone,
        String addressLine,
        String city,
        String state,
        String pincode,
        boolean isDefault
) {}
