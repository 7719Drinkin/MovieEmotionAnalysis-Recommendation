package com.drinkindev.moviedataanalysis.module.admin.vo;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import java.time.LocalDate;
import java.util.List;
import lombok.Builder;

@Builder
public record MovieAdminDetailVO(
        @JsonSerialize(using = ToStringSerializer.class)
        Long movieId,
        String title,
        String originalTitle,
        String summary,
        String posterUrl,
        LocalDate releaseDate,
        Integer runtimeMinutes,
        String language,
        String region,
        String status,
        @JsonSerialize(contentUsing = ToStringSerializer.class)
        List<Long> directorIds,
        @JsonSerialize(contentUsing = ToStringSerializer.class)
        List<Long> actorIds,
        @JsonSerialize(contentUsing = ToStringSerializer.class)
        List<Long> genreIds,
        @JsonSerialize(contentUsing = ToStringSerializer.class)
        List<Long> tagIds,
        String updatedAt) {
}
