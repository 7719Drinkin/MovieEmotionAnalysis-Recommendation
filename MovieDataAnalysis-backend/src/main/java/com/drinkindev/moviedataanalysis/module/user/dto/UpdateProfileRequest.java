package com.drinkindev.moviedataanalysis.module.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record UpdateProfileRequest(
        @NotBlank @Size(min = 2, max = 24) String nickname,
        @Size(max = 512) String avatarUrl,
        @Size(max = 255) String bio,
        @Size(max = 16) String gender,
        LocalDate birthday,
        @Email @Size(max = 128) String email,
        @Size(max = 32) String phone
) {
}
