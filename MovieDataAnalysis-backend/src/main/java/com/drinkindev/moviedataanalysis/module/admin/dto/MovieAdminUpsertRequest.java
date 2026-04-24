package com.drinkindev.moviedataanalysis.module.admin.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public record MovieAdminUpsertRequest(
        @NotBlank @Size(max = 256) String title,
        @Size(max = 256) String originalTitle,
        @NotBlank @Size(max = 5000) String summary,
        @Size(max = 512) String posterUrl,
        LocalDate releaseDate,
        @Min(1) Integer runtimeMinutes,
        @Size(max = 64) String language,
        @Size(max = 64) String region,
        @Size(max = 64) List<@Positive Long> directorIds,
        @Size(max = 256) List<@Positive Long> actorIds,
        @Size(max = 128) List<@Positive Long> genreIds,
        @Size(max = 128) List<@Positive Long> tagIds,
        @Size(max = 32) String status) {
}

