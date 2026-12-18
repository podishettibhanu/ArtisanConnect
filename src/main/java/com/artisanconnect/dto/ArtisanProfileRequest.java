package com.artisanconnect.dto;

import jakarta.validation.constraints.NotBlank;

public record ArtisanProfileRequest(
        @NotBlank String name,
        String studio,
        String location,
        String specialty,
        String bio,
        String phone
) {}
