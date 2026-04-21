package com.drinkindev.moviedataanalysis.module.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record FavoriteDeleteRequest(
        @NotBlank String targetType,
        @NotNull Long targetId
) {
}
