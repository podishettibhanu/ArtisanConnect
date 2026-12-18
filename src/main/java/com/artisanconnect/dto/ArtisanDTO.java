package com.artisanconnect.dto;

public record ArtisanDTO(
        Long id,
        String name,
        String studio,
        String location,
        String specialty,
        String bio,
        String phone,
        boolean approved,
        Long userId,
        String email
) {}
