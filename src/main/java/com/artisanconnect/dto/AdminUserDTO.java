package com.artisanconnect.dto;

public record AdminUserDTO(
        Long id,
        String name,
        String email,
        String role,
        boolean enabled,
        String status,
        String createdAt,
        String studio,
        String location
) {}
