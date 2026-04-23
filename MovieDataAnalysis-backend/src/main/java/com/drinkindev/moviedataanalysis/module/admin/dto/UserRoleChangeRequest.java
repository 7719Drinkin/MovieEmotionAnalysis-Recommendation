package com.drinkindev.moviedataanalysis.module.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserRoleChangeRequest(
        @NotBlank String targetRole,
        @Size(max = 255) String reason) {
}
