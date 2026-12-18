package com.artisanconnect.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record RegisterRequest(
        @NotBlank String role,
        @NotBlank String name,
        @NotBlank @Email String email,
        @NotBlank String password,
        String phone,
        String studio,
        String location,
        String specialty,
        String bio
) {}
