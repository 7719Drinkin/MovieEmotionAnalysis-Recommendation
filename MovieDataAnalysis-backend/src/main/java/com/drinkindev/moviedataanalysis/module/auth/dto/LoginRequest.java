package com.drinkindev.moviedataanalysis.module.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Size(max = 128) String account,
        @NotBlank @Size(min = 6, max = 72) String password
) {
}
