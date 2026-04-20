package com.drinkindev.moviedataanalysis.module.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterRequest(
        @NotBlank @Pattern(regexp = "^[A-Za-z0-9_]{4,32}$") String username,
        @NotBlank @Size(min = 6, max = 72) String password,
        @Size(max = 64) String nickname,
        @Email @Size(max = 128) String email,
        @Pattern(regexp = "^$|^[0-9+\\-]{6,32}$") String phone
) {
}
