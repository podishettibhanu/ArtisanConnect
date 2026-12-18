package com.artisanconnect.dto;

import jakarta.validation.constraints.NotBlank;

public record CustomerProfileRequest(@NotBlank String name, String phone) {}
