package com.drinkindev.moviedataanalysis.module.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record FavoriteCreateRequest(
        @NotBlank String targetType,
        @NotNull Long targetId
) {
}
