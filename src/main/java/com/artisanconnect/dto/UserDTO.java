package com.artisanconnect.dto;

public record UserDTO(
        Long id,
        String email,
        String name,
        String role,
        String studio,
        String location,
        String specialty,
        String bio,
        String phone,
        boolean enabled
) {}
