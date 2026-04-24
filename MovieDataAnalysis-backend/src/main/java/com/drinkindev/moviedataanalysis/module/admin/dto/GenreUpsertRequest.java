package com.drinkindev.moviedataanalysis.module.admin.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record GenreUpsertRequest(
        @NotBlank @Size(max = 64) String name,
        @Positive Long parentId,
        @Min(0) Integer sortNo) {
}

